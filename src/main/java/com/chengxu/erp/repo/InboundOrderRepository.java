package com.chengxu.erp.repo;

import com.chengxu.erp.domain.InboundOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InboundOrderRepository extends JpaRepository<InboundOrder, Long> {

    long countByOrderNoStartingWith(String prefix);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    @Query("""
            select distinct o from InboundOrder o
            join fetch o.warehouse
            join fetch o.purchaseOrder p
            join fetch p.supplier
            left join fetch o.lines l
            left join fetch l.product
            order by o.createdAt desc, o.id desc
            """)
    List<InboundOrder> findAllDetail();

    @Query("""
            select distinct o from InboundOrder o
            join fetch o.warehouse
            join fetch o.purchaseOrder p
            join fetch p.supplier
            left join fetch o.lines l
            left join fetch l.product
            where o.id = :id
            """)
    Optional<InboundOrder> findDetail(@Param("id") Long id);
}
