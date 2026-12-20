package com.chengxu.erp.repo;

import com.chengxu.erp.domain.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    Optional<Supplier> findByCode(String code);

    boolean existsByCode(String code);

    @Query("""
            select s from Supplier s
            where (:keyword is null or :keyword = ''
                or lower(s.code) like lower(concat('%', :keyword, '%'))
                or lower(s.name) like lower(concat('%', :keyword, '%'))
                or lower(s.contact) like lower(concat('%', :keyword, '%')))
            order by s.code asc
            """)
    List<Supplier> search(@Param("keyword") String keyword);
}
