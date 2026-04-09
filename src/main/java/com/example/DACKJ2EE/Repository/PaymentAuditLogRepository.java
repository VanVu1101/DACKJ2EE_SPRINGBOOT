package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.PaymentAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PaymentAuditLogRepository extends JpaRepository<PaymentAuditLog, Long> {
    List<PaymentAuditLog> findByOrder_IdOrderByCreatedAtDesc(Long orderId);

    List<PaymentAuditLog> findByOrder_IdInOrderByCreatedAtDesc(Collection<Long> orderIds);
}
