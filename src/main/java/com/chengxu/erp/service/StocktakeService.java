package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Stocktake;
import com.chengxu.erp.domain.StocktakeLine;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.dto.StocktakeLineRequest;
import com.chengxu.erp.dto.StocktakeRequest;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.StocktakeRepository;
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
public class StocktakeService {

    private final StocktakeRepository stocktakeRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final StockService stockService;
    private final DocNoService docNoService;

    public StocktakeService(StocktakeRepository stocktakeRepository,
                            WarehouseRepository warehouseRepository,
                            ProductRepository productRepository,
                            StockService stockService,
                            DocNoService docNoService) {
        this.stocktakeRepository = stocktakeRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.stockService = stockService;
        this.docNoService = docNoService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        Auths.requireAny(Role.KEEPER);
        return stocktakeRepository.findAllDetail().stream().map(this::toDetail).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        Auths.requireAny(Role.KEEPER);
        Stocktake stocktake = stocktakeRepository.findDetail(id)
                .orElseThrow(() -> ApiException.notFound("盘点单不存在"));
        return toDetail(stocktake);
    }

    @Transactional
    public Map<String, Object> confirm(StocktakeRequest request) {
        Auths.requireAny(Role.KEEPER);
        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> ApiException.notFound("仓库不存在"));
        Stocktake stocktake = new Stocktake();
        stocktake.setOrderNo(docNoService.nextStocktakeNo());
        stocktake.setWarehouse(warehouse);
        stocktake.setRemark(request.getRemark());
        stocktake.setCreatedBy(Auths.currentDisplayName());
        stocktake.setCreatedAt(LocalDateTime.now());

        for (StocktakeLineRequest item : request.getLines()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> ApiException.notFound("商品不存在"));
            Money.requireNonNegative(item.getActualQty(), "实盘数量");
            BigDecimal actual = Money.qty(item.getActualQty());
            BigDecimal book = stockService.currentQty(warehouse.getId(), product.getId());
            stockService.adjustTo(warehouse.getId(), product.getId(), actual, stocktake.getOrderNo(),
                    "盘点调整");
            StocktakeLine line = new StocktakeLine();
            line.setProduct(product);
            line.setBookQty(book);
            line.setActualQty(actual);
            line.setDiffQty(actual.subtract(book));
            stocktake.addLine(line);
        }
        return toDetail(stocktakeRepository.save(stocktake));
    }

    private Map<String, Object> toDetail(Stocktake stocktake) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", stocktake.getId());
        map.put("orderNo", stocktake.getOrderNo());
        map.put("warehouseId", stocktake.getWarehouse().getId());
        map.put("warehouseName", stocktake.getWarehouse().getName());
        map.put("status", stocktake.getStatus().name());
        map.put("statusLabel", stocktake.getStatus().getLabel());
        map.put("remark", stocktake.getRemark());
        map.put("createdBy", stocktake.getCreatedBy());
        map.put("createdAt", stocktake.getCreatedAt());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (StocktakeLine line : stocktake.getLines()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", line.getId());
            row.put("productId", line.getProduct().getId());
            row.put("productCode", line.getProduct().getCode());
            row.put("productName", line.getProduct().getName());
            row.put("unit", line.getProduct().getUnit());
            row.put("bookQty", line.getBookQty());
            row.put("actualQty", line.getActualQty());
            row.put("diffQty", line.getDiffQty());
            lines.add(row);
        }
        map.put("lines", lines);
        return map;
    }
}
