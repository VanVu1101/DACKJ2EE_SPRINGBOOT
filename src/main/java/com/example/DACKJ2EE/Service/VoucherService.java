package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Voucher;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Repository.VoucherRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class VoucherService {

    public record VoucherValidationResult(boolean valid, String message) {}

    private final VoucherRepository voucherRepository;
    private final OrderRepository orderRepository;

    public VoucherService(VoucherRepository voucherRepository, OrderRepository orderRepository) {
        this.voucherRepository = voucherRepository;
        this.orderRepository = orderRepository;
    }

    @PostConstruct
    public void init() {
        if (voucherRepository.count() == 0) {
            Voucher v1 = new Voucher("CMSALE15", "Giam 15% cho don tu 100k", "PERCENTAGE", 15, 100000, LocalDate.now().plusYears(1));
            v1.setUsageLimit(200);
            v1.setPerUserLimit(2);
            voucherRepository.save(v1);

            Voucher v2 = new Voucher("COOLNEW30K", "Giam 30k cho don tu 149k", "AMOUNT", 30000, 149000, LocalDate.now().plusWeeks(1));
            v2.setUsageLimit(120);
            v2.setPerUserLimit(1);
            voucherRepository.save(v2);

            Voucher v3 = new Voucher("FREESHIP", "Mien phi van chuyen toi da 30k", "AMOUNT", 30000, 0, LocalDate.now().plusMonths(1));
            v3.setUsageLimit(500);
            v3.setPerUserLimit(3);
            voucherRepository.save(v3);
        }
    }

    public java.util.Optional<Voucher> findByCode(String code) {
        return voucherRepository.findByCode(code);
    }

    public java.util.List<Voucher> findAllActiveVouchers() {
        return voucherRepository.findAll().stream()
                .filter(v -> (v.getExpirationDate() == null || !v.getExpirationDate().isBefore(LocalDate.now()))
                        && v.getUsedCount() < v.getUsageLimit())
                .collect(java.util.stream.Collectors.toList());
    }

    public VoucherValidationResult validate(Voucher voucher, double orderTotal, String username) {
        if (voucher == null) {
            return new VoucherValidationResult(false, "Ma giam gia khong ton tai.");
        }

        // Loyalty voucher can be bound to one account.
        if (voucher.getOwnerUsername() != null && !voucher.getOwnerUsername().isBlank()) {
            if (username == null || username.isBlank() || !voucher.getOwnerUsername().equals(username)) {
                return new VoucherValidationResult(false, "Ma giam gia nay khong thuoc tai khoan cua ban.");
            }
        }

        if (voucher.getExpirationDate() != null && voucher.getExpirationDate().isBefore(LocalDate.now())) {
            return new VoucherValidationResult(false, "Ma giam gia da het han.");
        }

        if (voucher.getUsedCount() >= voucher.getUsageLimit()) {
            return new VoucherValidationResult(false, "Ma giam gia da dat toi han su dung tong.");
        }

        if (orderTotal < voucher.getMinOrderAmount()) {
            String minOrder = String.format("%,.0f", voucher.getMinOrderAmount()).replace(',', '.');
            return new VoucherValidationResult(false, "Don hang chua dat gia tri toi thieu " + minOrder + " d de dung ma nay.");
        }

        int perUserLimit = Math.max(voucher.getPerUserLimit(), 0);
        if (username != null && !username.isBlank() && perUserLimit > 0) {
            long usedByUser = orderRepository.countVoucherUsageByUser(username, voucher.getCode());
            if (usedByUser >= perUserLimit) {
                return new VoucherValidationResult(false, "Ban da dung het so lan cho phep cua ma giam gia nay.");
            }
        }

        return new VoucherValidationResult(true, "Ap dung ma giam gia thanh cong.");
    }

    public boolean isValid(Voucher voucher, double orderTotal) {
        return validate(voucher, orderTotal, null).valid();
    }

    public void incrementUsage(Voucher voucher) {
        voucher.setUsedCount(voucher.getUsedCount() + 1);
        voucherRepository.save(voucher);
    }

    public void decrementUsage(Voucher voucher) {
        if (voucher == null) {
            return;
        }
        voucher.setUsedCount(Math.max(0, voucher.getUsedCount() - 1));
        voucherRepository.save(voucher);
    }
}
