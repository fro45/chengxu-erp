package com.chengxu.erp.repo;

import com.chengxu.erp.domain.PurchaseOrder;
import com.chengxu.erp.domain.PurchaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    long countByOrderNoStartingWith(String prefix);

    @Query("""
            select distinct o from PurchaseOrder o
            join fetch o.supplier
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            where (:status is null or o.status = :status)
              and (:keyword is null or :keyword = ''
                   or lower(o.orderNo) like lower(concat('%', :keyword, '%'))
                   or lower(o.supplier.name) like lower(concat('%', :keyword, '%')))
            order by o.createdAt desc, o.id desc
            """)
    List<PurchaseOrder> search(@Param("status") PurchaseStatus status, @Param("keyword") String keyword);

    @Query("""
            select distinct o from PurchaseOrder o
            join fetch o.supplier
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            where o.id = :id
            """)
    Optional<PurchaseOrder> findDetail(@Param("id") Long id);

    @Query("""
            select distinct o from PurchaseOrder o
            join fetch o.supplier
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            where o.status in :statuses
            order by o.createdAt desc
            """)
    List<PurchaseOrder> findByStatusIn(@Param("statuses") Collection<PurchaseStatus> statuses);
}
