package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Query("""
            SELECT p
            FROM Product p
            WHERE (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
            """)
    List<Product> searchProducts(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    List<Product> findTop8ByOrderByIdDesc();
    List<Product> findTop8ByOrderByAverageRatingDesc();
    List<Product> findTop12ByOrderBySoldCountDesc();
    List<Product> findTop12ByOrderByAverageRatingDesc();
    List<Product> findByIdIn(List<Long> ids);

    @Query(value = "SELECT * FROM product WHERE category_id = :categoryId AND id <> :productId ORDER BY RAND() LIMIT 4", nativeQuery = true)
    List<Product> findRelatedProducts(@Param("categoryId") Long categoryId, @Param("productId") Long productId);
}