package com.chengxu.erp.repo;

import com.chengxu.erp.domain.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {

    Optional<Stock> findByWarehouseIdAndProductId(Long warehouseId, Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.warehouse.id = :warehouseId and s.product.id = :productId")
    Optional<Stock> findForUpdate(@Param("warehouseId") Long warehouseId, @Param("productId") Long productId);

    @Query("""
            select s from Stock s
            join fetch s.warehouse
            join fetch s.product
            where (:warehouseId is null or s.warehouse.id = :warehouseId)
              and (:productId is null or s.product.id = :productId)
            order by s.warehouse.id, s.product.code
            """)
    List<Stock> search(@Param("warehouseId") Long warehouseId, @Param("productId") Long productId);

    List<Stock> findByWarehouseId(Long warehouseId);
}
