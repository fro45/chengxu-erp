package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.InboundOrder;
import com.chengxu.erp.domain.InboundOrderLine;
import com.chengxu.erp.domain.LedgerType;
import com.chengxu.erp.domain.PurchaseOrder;
import com.chengxu.erp.domain.PurchaseOrderLine;
import com.chengxu.erp.domain.PurchaseStatus;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.dto.InboundLineRequest;
import com.chengxu.erp.dto.InboundRequest;
import com.chengxu.erp.repo.InboundOrderRepository;
import com.chengxu.erp.repo.WarehouseRepository;
import com.chengxu.erp.security.Auths;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InboundService {

    private final InboundOrderRepository inboundOrderRepository;
    private final WarehouseRepository warehouseRepository;
    private final PurchaseService purchaseService;
    private final StockService stockService;
    private final DocNoService docNoService;

    public InboundService(InboundOrderRepository inboundOrderRepository,
                          WarehouseRepository warehouseRepository,
                          PurchaseService purchaseService,
                          StockService stockService,
                          DocNoService docNoService) {
        this.inboundOrderRepository = inboundOrderRepository;
        this.warehouseRepository = warehouseRepository;
        this.purchaseService = purchaseService;
        this.stockService = stockService;
        this.docNoService = docNoService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        Auths.requireAny(Role.KEEPER);
        return inboundOrderRepository.findAllDetail().stream().map(this::toDetail).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        Auths.requireAny(Role.KEEPER);
        InboundOrder order = inboundOrderRepository.findDetail(id)
                .orElseThrow(() -> ApiException.notFound("入库单不存在"));
        return toDetail(order);
    }

    @Transactional
    public Map<String, Object> receive(InboundRequest request) {
        Auths.requireAny(Role.KEEPER);
        PurchaseOrder purchaseOrder = purchaseService.require(request.getPurchaseOrderId());
        if (purchaseOrder.getStatus() != PurchaseStatus.SUBMITTED
                && purchaseOrder.getStatus() != PurchaseStatus.PARTIAL) {
            throw ApiException.badRequest("只有已提交或部分入库的采购单可以收货");
        }
        Long warehouseId = request.getWarehouseId() == null
                ? purchaseOrder.getWarehouse().getId()
                : request.getWarehouseId();
        if (!warehouseId.equals(purchaseOrder.getWarehouse().getId())) {
            throw ApiException.badRequest("收货仓库必须与采购单指定仓库一致");
        }
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> ApiException.notFound("仓库不存在"));

        Map<Long, PurchaseOrderLine> lineMap = new HashMap<>();
        for (PurchaseOrderLine line : purchaseOrder.getLines()) {
            lineMap.put(line.getId(), line);
        }

        InboundOrder inbound = new InboundOrder();
        inbound.setOrderNo(docNoService.nextInboundNo());
        inbound.setPurchaseOrder(purchaseOrder);
        inbound.setWarehouse(warehouse);
        inbound.setRemark(request.getRemark());
        inbound.setCreatedBy(Auths.currentDisplayName());
        inbound.setCreatedAt(LocalDateTime.now());

        for (InboundLineRequest item : request.getLines()) {
            PurchaseOrderLine poLine = lineMap.get(item.getPurchaseOrderLineId());
            if (poLine == null) {
                throw ApiException.badRequest("收货明细不属于当前采购单");
            }
            BigDecimal qty = Money.qty(item.getQty());
            Money.requirePositiveQty(qty, "收货数量");
            BigDecimal remaining = poLine.remainingQty();
            if (qty.compareTo(remaining) > 0) {
                throw ApiException.badRequest("超收被拒绝：" + poLine.getProduct().getName()
                        + " 未入库数量 " + remaining.stripTrailingZeros().toPlainString()
                        + poLine.getProduct().getUnit() + "，本次收货 "
                        + qty.stripTrailingZeros().toPlainString() + poLine.getProduct().getUnit());
            }
            poLine.setReceivedQty(Money.qty(poLine.getReceivedQty().add(qty)));
            InboundOrderLine inboundLine = new InboundOrderLine();
            inboundLine.setPurchaseOrderLine(poLine);
            inboundLine.setProduct(poLine.getProduct());
            inboundLine.setQty(qty);
            inbound.addLine(inboundLine);
            stockService.increase(warehouse.getId(), poLine.getProduct().getId(), qty,
                    LedgerType.INBOUND, inbound.getOrderNo(),
                    "采购单 " + purchaseOrder.getOrderNo() + " 收货");
        }

        purchaseService.refreshReceiveStatus(purchaseOrder);
        return toDetail(inboundOrderRepository.save(inbound));
    }

    private Map<String, Object> toDetail(InboundOrder order) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("purchaseOrderId", order.getPurchaseOrder().getId());
        map.put("purchaseOrderNo", order.getPurchaseOrder().getOrderNo());
        map.put("supplierName", order.getPurchaseOrder().getSupplier().getName());
        map.put("warehouseId", order.getWarehouse().getId());
        map.put("warehouseName", order.getWarehouse().getName());
        map.put("status", order.getStatus().name());
        map.put("statusLabel", order.getStatus().getLabel());
        map.put("remark", order.getRemark());
        map.put("createdBy", order.getCreatedBy());
        map.put("createdAt", order.getCreatedAt());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (InboundOrderLine line : order.getLines()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", line.getId());
            row.put("productId", line.getProduct().getId());
            row.put("productCode", line.getProduct().getCode());
            row.put("productName", line.getProduct().getName());
            row.put("unit", line.getProduct().getUnit());
            row.put("qty", line.getQty());
            lines.add(row);
        }
        map.put("lines", lines);
        return map;
    }
}
