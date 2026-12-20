package com.chengxu.erp.repo;

import com.chengxu.erp.domain.Stocktake;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StocktakeRepository extends JpaRepository<Stocktake, Long> {

    long countByOrderNoStartingWith(String prefix);

    @Query("""
            select distinct o from Stocktake o
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            order by o.createdAt desc, o.id desc
            """)
    List<Stocktake> findAllDetail();

    @Query("""
            select distinct o from Stocktake o
            join fetch o.warehouse
            left join fetch o.lines l
            left join fetch l.product
            where o.id = :id
            """)
    Optional<Stocktake> findDetail(@Param("id") Long id);
}
