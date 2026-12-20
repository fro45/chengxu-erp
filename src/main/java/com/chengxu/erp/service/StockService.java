package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.LedgerType;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.Stock;
import com.chengxu.erp.domain.StockLedger;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.StockLedgerRepository;
import com.chengxu.erp.repo.StockRepository;
import com.chengxu.erp.repo.WarehouseRepository;
import com.chengxu.erp.security.Auths;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class StockService {

    private final StockRepository stockRepository;
    private final StockLedgerRepository ledgerRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;

    public StockService(StockRepository stockRepository,
                        StockLedgerRepository ledgerRepository,
                        WarehouseRepository warehouseRepository,
                        ProductRepository productRepository) {
        this.stockRepository = stockRepository;
        this.ledgerRepository = ledgerRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public BigDecimal currentQty(Long warehouseId, Long productId) {
        return stockRepository.findByWarehouseIdAndProductId(warehouseId, productId)
                .map(Stock::getQuantity)
                .orElse(BigDecimal.ZERO.setScale(Money.QTY_SCALE));
    }

    @Transactional
    public Stock increase(Long warehouseId, Long productId, BigDecimal qty, LedgerType type,
                          String refNo, String remark) {
        return change(warehouseId, productId, Money.qty(qty), type, refNo, remark, false);
    }

    @Transactional
    public Stock decrease(Long warehouseId, Long productId, BigDecimal qty, LedgerType type,
                          String refNo, String remark) {
        return change(warehouseId, productId, Money.qty(qty).negate(), type, refNo, remark, true);
    }

    @Transactional
    public Stock adjustTo(Long warehouseId, Long productId, BigDecimal actualQty, String refNo, String remark) {
        Money.requireNonNegative(actualQty, "实盘数量");
        Stock stock = lockOrCreate(warehouseId, productId);
        BigDecimal target = Money.qty(actualQty);
        BigDecimal before = Money.qty(stock.getQuantity());
        BigDecimal change = target.subtract(before);
        if (change.compareTo(BigDecimal.ZERO) == 0) {
            return stock;
        }
        stock.setQuantity(target);
        writeLedger(stock, LedgerType.STOCKTAKE, refNo, change, before, target, remark);
        return stock;
    }

    private Stock change(Long warehouseId, Long productId, BigDecimal signedQty, LedgerType type,
                         String refNo, String remark, boolean rejectIfInsufficient) {
        if (signedQty.compareTo(BigDecimal.ZERO) == 0) {
            throw ApiException.badRequest("变动数量不能为 0");
        }
        Stock stock = lockOrCreate(warehouseId, productId);
        BigDecimal before = Money.qty(stock.getQuantity());
        BigDecimal after = before.add(signedQty);
        if (rejectIfInsufficient && after.compareTo(BigDecimal.ZERO) < 0) {
            Product product = stock.getProduct();
            throw ApiException.badRequest("库存不足，无法出库：" + product.getName()
                    + " 当前库存 " + before.stripTrailingZeros().toPlainString()
                    + product.getUnit() + "，本次需要 "
                    + signedQty.abs().stripTrailingZeros().toPlainString() + product.getUnit());
        }
        if (after.compareTo(BigDecimal.ZERO) < 0) {
            throw ApiException.badRequest("库存不能调整为负数");
        }
        stock.setQuantity(after);
        writeLedger(stock, type, refNo, signedQty, before, after, remark);
        return stock;
    }

    private Stock lockOrCreate(Long warehouseId, Long productId) {
        return stockRepository.findForUpdate(warehouseId, productId)
                .orElseGet(() -> createThenLock(warehouseId, productId));
    }

    private Stock createThenLock(Long warehouseId, Long productId) {
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> ApiException.notFound("仓库不存在"));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        try {
            Stock created = new Stock();
            created.setWarehouse(warehouse);
            created.setProduct(product);
            created.setQuantity(BigDecimal.ZERO.setScale(Money.QTY_SCALE));
            stockRepository.saveAndFlush(created);
        } catch (DataIntegrityViolationException ignored) {
            // concurrent insert of the same warehouse-product row
        }
        return stockRepository.findForUpdate(warehouseId, productId)
                .orElseThrow(() -> ApiException.badRequest("库存记录锁定失败，请重试"));
    }

    private void writeLedger(Stock stock, LedgerType type, String refNo, BigDecimal change,
                             BigDecimal before, BigDecimal after, String remark) {
        StockLedger ledger = new StockLedger();
        ledger.setWarehouse(stock.getWarehouse());
        ledger.setProduct(stock.getProduct());
        ledger.setType(type);
        ledger.setRefNo(refNo);
        ledger.setChangeQty(Money.qty(change));
        ledger.setBeforeQty(before);
        ledger.setAfterQty(after);
        ledger.setRemark(remark);
        ledger.setOperatorName(safeOperator());
        ledger.setCreatedAt(LocalDateTime.now());
        ledgerRepository.save(ledger);
    }

    private String safeOperator() {
        try {
            return Auths.currentDisplayName();
        } catch (Exception ex) {
            return "系统";
        }
    }
}
