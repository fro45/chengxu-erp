package com.chengxu.erp.repo;

import com.chengxu.erp.domain.OutboundOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OutboundOrderRepository extends JpaRepository<OutboundOrder, Long> {

    long countByOrderNoStartingWith(String prefix);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    @Query("""
            select distinct o from OutboundOrder o
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            order by o.createdAt desc, o.id desc
            """)
    List<OutboundOrder> findAllDetail();

    @Query("""
            select distinct o from OutboundOrder o
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            where o.id = :id
            """)
    Optional<OutboundOrder> findDetail(@Param("id") Long id);
}
