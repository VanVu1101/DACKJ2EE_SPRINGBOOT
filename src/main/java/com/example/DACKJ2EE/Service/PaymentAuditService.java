package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.PaymentAuditLog;
import com.example.DACKJ2EE.Repository.PaymentAuditLogRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class PaymentAuditService {

    private final PaymentAuditLogRepository paymentAuditLogRepository;

    public PaymentAuditService(PaymentAuditLogRepository paymentAuditLogRepository) {
        this.paymentAuditLogRepository = paymentAuditLogRepository;
    }

    public void logPayPalEvent(Order order,
                               String eventType,
                               String paypalOrderId,
                               String token,
                               String captureStatus,
                               String message) {
        if (order == null) {
            return;
        }

        PaymentAuditLog log = new PaymentAuditLog();
        log.setOrder(order);
        log.setEventType(defaultString(eventType, "UNKNOWN"));
        log.setProvider("PAYPAL");
        log.setPaypalOrderId(paypalOrderId);
        log.setPaypalToken(token);
        log.setCaptureStatus(defaultString(captureStatus, "UNKNOWN"));
        log.setMessage(message);
        paymentAuditLogRepository.save(log);
    }

    public List<PaymentAuditLog> findByOrderId(Long orderId) {
        if (orderId == null) {
            return List.of();
        }
        return paymentAuditLogRepository.findByOrder_IdOrderByCreatedAtDesc(orderId);
    }

    public List<PaymentAuditLog> findByOrderIds(Collection<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return paymentAuditLogRepository.findByOrder_IdInOrderByCreatedAtDesc(orderIds);
    }

    private String defaultString(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }
}
