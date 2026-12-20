package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.PurchaseOrder;
import com.chengxu.erp.domain.PurchaseOrderLine;
import com.chengxu.erp.domain.PurchaseStatus;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Supplier;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.dto.PurchaseLineRequest;
import com.chengxu.erp.dto.PurchaseOrderRequest;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.PurchaseOrderRepository;
import com.chengxu.erp.repo.SupplierRepository;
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
public class PurchaseService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final DocNoService docNoService;

    public PurchaseService(PurchaseOrderRepository purchaseOrderRepository,
                           SupplierRepository supplierRepository,
                           WarehouseRepository warehouseRepository,
                           ProductRepository productRepository,
                           DocNoService docNoService) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierRepository = supplierRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.docNoService = docNoService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String status, String keyword) {
        Auths.requireAny(Role.BUYER, Role.KEEPER);
        PurchaseStatus parsed = parseStatus(status);
        return purchaseOrderRepository.search(parsed, keyword).stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        Auths.requireAny(Role.BUYER, Role.KEEPER);
        return toDetail(require(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> pendingInbound() {
        Auths.requireAny(Role.BUYER, Role.KEEPER);
        return purchaseOrderRepository.findByStatusIn(List.of(PurchaseStatus.SUBMITTED, PurchaseStatus.PARTIAL))
                .stream().map(this::toDetail).toList();
    }

    @Transactional
    public Map<String, Object> create(PurchaseOrderRequest request) {
        Auths.requireAny(Role.BUYER);
        PurchaseOrder order = new PurchaseOrder();
        order.setOrderNo(docNoService.nextPurchaseNo());
        fillHeader(order, request);
        order.setStatus(PurchaseStatus.DRAFT);
        order.setCreatedBy(Auths.currentDisplayName());
        order.setCreatedAt(LocalDateTime.now());
        applyLines(order, request.getLines());
        return toDetail(purchaseOrderRepository.save(order));
    }

    @Transactional
    public Map<String, Object> update(Long id, PurchaseOrderRequest request) {
        Auths.requireAny(Role.BUYER);
        PurchaseOrder order = require(id);
        if (order.getStatus() != PurchaseStatus.DRAFT) {
            throw ApiException.badRequest("只有草稿状态的采购单可以修改");
        }
        fillHeader(order, request);
        order.getLines().clear();
        applyLines(order, request.getLines());
        return toDetail(purchaseOrderRepository.save(order));
    }

    @Transactional
    public Map<String, Object> submit(Long id) {
        Auths.requireAny(Role.BUYER);
        PurchaseOrder order = require(id);
        if (order.getStatus() != PurchaseStatus.DRAFT) {
            throw ApiException.badRequest("只有草稿状态的采购单可以提交");
        }
        if (order.getLines().isEmpty()) {
            throw ApiException.badRequest("采购单没有明细，无法提交");
        }
        order.setStatus(PurchaseStatus.SUBMITTED);
        order.setSubmittedAt(LocalDateTime.now());
        return toDetail(order);
    }

    @Transactional
    public Map<String, Object> cancel(Long id) {
        Auths.requireAny(Role.BUYER);
        PurchaseOrder order = require(id);
        if (order.getStatus() != PurchaseStatus.DRAFT && order.getStatus() != PurchaseStatus.SUBMITTED) {
            throw ApiException.badRequest("仅未入库的草稿或已提交采购单可以取消");
        }
        boolean received = order.getLines().stream()
                .anyMatch(line -> line.getReceivedQty().compareTo(BigDecimal.ZERO) > 0);
        if (received) {
            throw ApiException.badRequest("采购单已有入库记录，不能取消");
        }
        order.setStatus(PurchaseStatus.CANCELLED);
        return toDetail(order);
    }

    public PurchaseOrder require(Long id) {
        return purchaseOrderRepository.findDetail(id)
                .orElseThrow(() -> ApiException.notFound("采购单不存在"));
    }

    public void refreshReceiveStatus(PurchaseOrder order) {
        boolean anyReceived = false;
        boolean allReceived = true;
        for (PurchaseOrderLine line : order.getLines()) {
            if (line.getReceivedQty().compareTo(BigDecimal.ZERO) > 0) {
                anyReceived = true;
            }
            if (line.getReceivedQty().compareTo(line.getQty()) < 0) {
                allReceived = false;
            }
        }
        if (allReceived) {
            order.setStatus(PurchaseStatus.COMPLETED);
        } else if (anyReceived) {
            order.setStatus(PurchaseStatus.PARTIAL);
        }
    }

    public Map<String, Object> toDetail(PurchaseOrder order) {
        Map<String, Object> map = toSummary(order);
        List<Map<String, Object>> lines = new ArrayList<>();
        for (PurchaseOrderLine line : order.getLines()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", line.getId());
            row.put("productId", line.getProduct().getId());
            row.put("productCode", line.getProduct().getCode());
            row.put("productName", line.getProduct().getName());
            row.put("spec", line.getProduct().getSpec());
            row.put("unit", line.getProduct().getUnit());
            row.put("qty", line.getQty());
            row.put("unitPrice", line.getUnitPrice());
            row.put("amount", line.getAmount());
            row.put("receivedQty", line.getReceivedQty());
            row.put("remainingQty", line.remainingQty());
            lines.add(row);
        }
        map.put("lines", lines);
        return map;
    }

    private Map<String, Object> toSummary(PurchaseOrder order) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("supplierId", order.getSupplier().getId());
        map.put("supplierName", order.getSupplier().getName());
        map.put("warehouseId", order.getWarehouse().getId());
        map.put("warehouseName", order.getWarehouse().getName());
        map.put("status", order.getStatus().name());
        map.put("statusLabel", order.getStatus().getLabel());
        map.put("totalAmount", order.getTotalAmount());
        map.put("remark", order.getRemark());
        map.put("createdBy", order.getCreatedBy());
        map.put("createdAt", order.getCreatedAt());
        map.put("submittedAt", order.getSubmittedAt());
        return map;
    }

    private void fillHeader(PurchaseOrder order, PurchaseOrderRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> ApiException.notFound("供应商不存在"));
        if (!supplier.isEnabled()) {
            throw ApiException.badRequest("供应商已停用，不能下单");
        }
        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> ApiException.notFound("仓库不存在"));
        order.setSupplier(supplier);
        order.setWarehouse(warehouse);
        order.setRemark(request.getRemark());
    }

    private void applyLines(PurchaseOrder order, List<PurchaseLineRequest> lines) {
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseLineRequest item : lines) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> ApiException.notFound("商品不存在"));
            if (!product.isEnabled()) {
                throw ApiException.badRequest("商品已停用：" + product.getName());
            }
            Money.requirePositiveQty(item.getQty(), "采购数量");
            Money.requireNonNegative(item.getUnitPrice(), "采购单价");
            PurchaseOrderLine line = new PurchaseOrderLine();
            line.setProduct(product);
            line.setQty(Money.qty(item.getQty()));
            line.setUnitPrice(Money.price(item.getUnitPrice()));
            line.setAmount(Money.amount(line.getQty(), line.getUnitPrice()));
            line.setReceivedQty(BigDecimal.ZERO.setScale(Money.QTY_SCALE));
            order.addLine(line);
            total = total.add(line.getAmount());
        }
        order.setTotalAmount(Money.amount(total));
    }

    private PurchaseStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PurchaseStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("采购单状态不正确");
        }
    }
}
