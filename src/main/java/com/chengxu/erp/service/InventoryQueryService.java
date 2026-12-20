package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.domain.LedgerType;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Stock;
import com.chengxu.erp.domain.StockLedger;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.StockLedgerRepository;
import com.chengxu.erp.repo.StockRepository;
import com.chengxu.erp.security.Auths;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InventoryQueryService {

    private final StockRepository stockRepository;
    private final StockLedgerRepository ledgerRepository;
    private final ProductRepository productRepository;

    public InventoryQueryService(StockRepository stockRepository,
                                 StockLedgerRepository ledgerRepository,
                                 ProductRepository productRepository) {
        this.stockRepository = stockRepository;
        this.ledgerRepository = ledgerRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> stocks(Long warehouseId, Long productId, boolean lowOnly) {
        Auths.requireAny(Role.KEEPER, Role.BUYER);
        List<Stock> stocks = stockRepository.search(warehouseId, productId);
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Stock stock : stockRepository.search(null, productId)) {
            totals.merge(stock.getProduct().getId(), stock.getQuantity(), BigDecimal::add);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Stock stock : stocks) {
            Product product = stock.getProduct();
            BigDecimal totalQty = totals.getOrDefault(product.getId(), BigDecimal.ZERO);
            boolean low = totalQty.compareTo(product.getSafetyStock()) < 0;
            if (lowOnly && !low) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", stock.getId());
            row.put("warehouseId", stock.getWarehouse().getId());
            row.put("warehouseName", stock.getWarehouse().getName());
            row.put("productId", product.getId());
            row.put("productCode", product.getCode());
            row.put("productName", product.getName());
            row.put("spec", product.getSpec());
            row.put("unit", product.getUnit());
            row.put("quantity", stock.getQuantity());
            row.put("totalQty", totalQty);
            row.put("safetyStock", product.getSafetyStock());
            row.put("purchasePrice", product.getPurchasePrice());
            row.put("amount", stock.getQuantity().multiply(product.getPurchasePrice())
                    .setScale(2, java.math.RoundingMode.HALF_UP));
            row.put("low", low);
            rows.add(row);
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ledgers(Long warehouseId, Long productId, String type) {
        Auths.requireAny(Role.KEEPER);
        LedgerType parsed = parseType(type);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (StockLedger ledger : ledgerRepository.search(warehouseId, productId, parsed)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", ledger.getId());
            row.put("warehouseName", ledger.getWarehouse().getName());
            row.put("productCode", ledger.getProduct().getCode());
            row.put("productName", ledger.getProduct().getName());
            row.put("unit", ledger.getProduct().getUnit());
            row.put("type", ledger.getType().name());
            row.put("typeLabel", ledger.getType().getLabel());
            row.put("refNo", ledger.getRefNo());
            row.put("changeQty", ledger.getChangeQty());
            row.put("beforeQty", ledger.getBeforeQty());
            row.put("afterQty", ledger.getAfterQty());
            row.put("remark", ledger.getRemark());
            row.put("operatorName", ledger.getOperatorName());
            row.put("createdAt", ledger.getCreatedAt());
            rows.add(row);
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> lowStockProducts() {
        List<Product> products = productRepository.findAll();
        List<Stock> stocks = stockRepository.search(null, null);
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Stock stock : stocks) {
            totals.merge(stock.getProduct().getId(), stock.getQuantity(), BigDecimal::add);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Product product : products) {
            BigDecimal total = totals.getOrDefault(product.getId(), BigDecimal.ZERO);
            if (total.compareTo(product.getSafetyStock()) < 0) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("productId", product.getId());
                row.put("productCode", product.getCode());
                row.put("productName", product.getName());
                row.put("unit", product.getUnit());
                row.put("totalQty", total);
                row.put("safetyStock", product.getSafetyStock());
                rows.add(row);
            }
        }
        return rows;
    }

    private LedgerType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return LedgerType.valueOf(type);
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("流水类型不正确");
        }
    }
}
