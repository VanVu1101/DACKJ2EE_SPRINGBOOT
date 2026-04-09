package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUser_UsernameOrderByCreatedAtDesc(String username);
    List<Order> findByUser_UsernameAndStatusOrderByCreatedAtDesc(String username, OrderStatus status);
    Optional<Order> findByPaypalOrderId(String paypalOrderId);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.user.username = :username AND o.voucherCode = :voucherCode AND o.status <> com.example.DACKJ2EE.Model.OrderStatus.CANCELLED")
    long countVoucherUsageByUser(@Param("username") String username, @Param("voucherCode") String voucherCode);

    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countOrdersByStatus();
}
