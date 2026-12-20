package com.chengxu.erp.service;

import com.chengxu.erp.domain.PurchaseStatus;
import com.chengxu.erp.domain.Stock;
import com.chengxu.erp.repo.InboundOrderRepository;
import com.chengxu.erp.repo.OutboundOrderRepository;
import com.chengxu.erp.repo.PurchaseOrderRepository;
import com.chengxu.erp.repo.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final StockRepository stockRepository;
    private final InboundOrderRepository inboundOrderRepository;
    private final OutboundOrderRepository outboundOrderRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final InventoryQueryService inventoryQueryService;
    private final PurchaseService purchaseService;

    public DashboardService(StockRepository stockRepository,
                            InboundOrderRepository inboundOrderRepository,
                            OutboundOrderRepository outboundOrderRepository,
                            PurchaseOrderRepository purchaseOrderRepository,
                            InventoryQueryService inventoryQueryService,
                            PurchaseService purchaseService) {
        this.stockRepository = stockRepository;
        this.inboundOrderRepository = inboundOrderRepository;
        this.outboundOrderRepository = outboundOrderRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.inventoryQueryService = inventoryQueryService;
        this.purchaseService = purchaseService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        BigDecimal stockAmount = BigDecimal.ZERO;
        for (Stock stock : stockRepository.search(null, null)) {
            stockAmount = stockAmount.add(stock.getQuantity().multiply(stock.getProduct().getPurchasePrice()));
        }
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("stockAmount", stockAmount.setScale(2, RoundingMode.HALF_UP));
        map.put("todayInboundCount", inboundOrderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end));
        map.put("todayOutboundCount", outboundOrderRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end));
        List<Map<String, Object>> lowStock = inventoryQueryService.lowStockProducts();
        map.put("lowStockCount", lowStock.size());
        map.put("lowStockItems", lowStock);
        var pending = purchaseOrderRepository.findByStatusIn(List.of(PurchaseStatus.SUBMITTED, PurchaseStatus.PARTIAL));
        map.put("pendingInboundCount", pending.size());
        map.put("pendingInboundOrders", pending.stream().map(purchaseService::toDetail).toList());
        return map;
    }
}
