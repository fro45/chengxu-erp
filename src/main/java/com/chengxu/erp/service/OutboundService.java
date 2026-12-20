package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.LedgerType;
import com.chengxu.erp.domain.OutboundOrder;
import com.chengxu.erp.domain.OutboundOrderLine;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.dto.OutboundLineRequest;
import com.chengxu.erp.dto.OutboundRequest;
import com.chengxu.erp.repo.OutboundOrderRepository;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.WarehouseRepository;
import com.chengxu.erp.security.Auths;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OutboundService {

    private final OutboundOrderRepository outboundOrderRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final StockService stockService;
    private final DocNoService docNoService;

    public OutboundService(OutboundOrderRepository outboundOrderRepository,
                           WarehouseRepository warehouseRepository,
                           ProductRepository productRepository,
                           StockService stockService,
                           DocNoService docNoService) {
        this.outboundOrderRepository = outboundOrderRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.stockService = stockService;
        this.docNoService = docNoService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        Auths.requireAny(Role.KEEPER);
        return outboundOrderRepository.findAllDetail().stream().map(this::toDetail).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        Auths.requireAny(Role.KEEPER);
        OutboundOrder order = outboundOrderRepository.findDetail(id)
                .orElseThrow(() -> ApiException.notFound("出库单不存在"));
        return toDetail(order);
    }

    @Transactional
    public Map<String, Object> create(OutboundRequest request) {
        Auths.requireAny(Role.KEEPER);
        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> ApiException.notFound("仓库不存在"));
        OutboundOrder order = new OutboundOrder();
        order.setOrderNo(docNoService.nextOutboundNo());
        order.setWarehouse(warehouse);
        order.setCustomerName(request.getCustomerName().trim());
        order.setRemark(request.getRemark());
        order.setCreatedBy(Auths.currentDisplayName());
        order.setCreatedAt(LocalDateTime.now());

        BigDecimal total = BigDecimal.ZERO;
        for (OutboundLineRequest item : request.getLines()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> ApiException.notFound("商品不存在"));
            BigDecimal qty = Money.qty(item.getQty());
            Money.requirePositiveQty(qty, "出库数量");
            stockService.decrease(warehouse.getId(), product.getId(), qty, LedgerType.OUTBOUND,
                    order.getOrderNo(), "销售出库：" + order.getCustomerName());
            OutboundOrderLine line = new OutboundOrderLine();
            line.setProduct(product);
            line.setQty(qty);
            line.setUnitPrice(Money.price(product.getSalePrice()));
            line.setAmount(Money.amount(qty, product.getSalePrice()));
            order.addLine(line);
            total = total.add(line.getAmount());
        }
        order.setTotalAmount(Money.amount(total));
        return toDetail(outboundOrderRepository.save(order));
    }

    private Map<String, Object> toDetail(OutboundOrder order) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("warehouseId", order.getWarehouse().getId());
        map.put("warehouseName", order.getWarehouse().getName());
        map.put("customerName", order.getCustomerName());
        map.put("status", order.getStatus().name());
        map.put("statusLabel", order.getStatus().getLabel());
        map.put("totalAmount", order.getTotalAmount());
        map.put("remark", order.getRemark());
        map.put("createdBy", order.getCreatedBy());
        map.put("createdAt", order.getCreatedAt());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (OutboundOrderLine line : order.getLines()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", line.getId());
            row.put("productId", line.getProduct().getId());
            row.put("productCode", line.getProduct().getCode());
            row.put("productName", line.getProduct().getName());
            row.put("unit", line.getProduct().getUnit());
            row.put("qty", line.getQty());
            row.put("unitPrice", line.getUnitPrice());
            row.put("amount", line.getAmount());
            lines.add(row);
        }
        map.put("lines", lines);
        return map;
    }
}
