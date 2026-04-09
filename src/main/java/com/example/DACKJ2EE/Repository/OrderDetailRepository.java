package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.OrderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface OrderDetailRepository extends JpaRepository<OrderDetail, Long> {

    @Query("SELECT d.product, SUM(d.quantity) as totalQty FROM OrderDetail d " +
           "JOIN d.order o " +
           "WHERE o.status = 'COMPLETED' " +
           "GROUP BY d.product " +
           "ORDER BY totalQty DESC")
    List<Object[]> findTopSellingProducts(Pageable pageable);

    @Query("SELECT p.category.name, SUM(d.price * d.quantity) FROM OrderDetail d " +
           "JOIN d.product p " +
           "JOIN d.order o " +
           "WHERE o.status = 'COMPLETED' " +
           "GROUP BY p.category.name")
    List<Object[]> findRevenueByCategory();

    @Query("""
            SELECT d.product.id, SUM(d.quantity)
            FROM OrderDetail d
            JOIN d.order o
            WHERE o.user.username = :username
              AND o.status IN ('PROCESSING', 'SHIPPING', 'COMPLETED')
            GROUP BY d.product.id
            ORDER BY SUM(d.quantity) DESC
            """)
    List<Object[]> findPurchasedProductScoresByUsername(@Param("username") String username, Pageable pageable);

    @Query("""
            SELECT od2.product.id, SUM(od2.quantity)
            FROM OrderDetail od1
            JOIN od1.order o
            JOIN o.orderDetails od2
            WHERE od1.product.id = :productId
              AND od2.product.id <> :productId
              AND o.status IN ('PROCESSING', 'SHIPPING', 'COMPLETED')
            GROUP BY od2.product.id
            ORDER BY SUM(od2.quantity) DESC
            """)
    List<Object[]> findAlsoBoughtProductScores(@Param("productId") Long productId, Pageable pageable);
}
