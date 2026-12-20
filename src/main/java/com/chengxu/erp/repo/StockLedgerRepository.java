package com.chengxu.erp.repo;

import com.chengxu.erp.domain.LedgerType;
import com.chengxu.erp.domain.StockLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StockLedgerRepository extends JpaRepository<StockLedger, Long> {

    @Query("""
            select l from StockLedger l
            join fetch l.warehouse
            join fetch l.product
            where (:warehouseId is null or l.warehouse.id = :warehouseId)
              and (:productId is null or l.product.id = :productId)
              and (:type is null or l.type = :type)
            order by l.createdAt desc, l.id desc
            """)
    List<StockLedger> search(@Param("warehouseId") Long warehouseId,
                             @Param("productId") Long productId,
                             @Param("type") LedgerType type);

    List<StockLedger> findByWarehouseIdAndProductIdOrderByIdAsc(Long warehouseId, Long productId);
}
