package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.OrderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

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
}
