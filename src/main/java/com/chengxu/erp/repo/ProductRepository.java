package com.chengxu.erp.repo;

import com.chengxu.erp.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByCode(String code);

    boolean existsByCode(String code);

    @Query("""
            select p from Product p
            where (:keyword is null or :keyword = ''
                or lower(p.code) like lower(concat('%', :keyword, '%'))
                or lower(p.name) like lower(concat('%', :keyword, '%'))
                or lower(p.spec) like lower(concat('%', :keyword, '%')))
            order by p.code asc
            """)
    List<Product> search(@Param("keyword") String keyword);
}
