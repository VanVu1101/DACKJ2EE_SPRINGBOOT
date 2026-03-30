package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Voucher;
import com.example.DACKJ2EE.Repository.VoucherRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class VoucherService {

    private final VoucherRepository voucherRepository;

    public VoucherService(VoucherRepository voucherRepository) {
        this.voucherRepository = voucherRepository;
    }

    @PostConstruct
    public void init() {
        if (voucherRepository.count() == 0) {
            voucherRepository.save(new Voucher("CMSALE15", "Giảm 15% cho đơn từ 100k", "PERCENTAGE", 15, 100000, LocalDate.now().plusYears(1)));
            voucherRepository.save(new Voucher("COOLNEW30K", "Giảm 30k cho đơn từ 149k", "AMOUNT", 30000, 149000, LocalDate.now().plusWeeks(1)));
            voucherRepository.save(new Voucher("FREESHIP", "Miễn phí vận chuyển (tối đa 30k)", "AMOUNT", 30000, 0, LocalDate.now().plusMonths(1)));
            voucherRepository.save(new Voucher("TEST10", "Giam 10%", "PERCENTAGE", 10, 0, LocalDate.now().plusMonths(1)));
        }
    }

    public java.util.Optional<Voucher> findByCode(String code) {
        return voucherRepository.findByCode(code);
    }

    public java.util.List<Voucher> findAllActiveVouchers() {
        return voucherRepository.findAll().stream()
                .filter(v -> (v.getExpirationDate() == null || v.getExpirationDate().isAfter(LocalDate.now())) && v.getUsedCount() < v.getUsageLimit())
                .collect(java.util.stream.Collectors.toList());
    }

    public boolean isValid(Voucher voucher, double orderTotal) {
        if (voucher == null) return false;
        if (voucher.getExpirationDate() != null && voucher.getExpirationDate().isBefore(LocalDate.now())) return false;
        if (voucher.getUsedCount() >= voucher.getUsageLimit()) return false;
        if (orderTotal < voucher.getMinOrderAmount()) return false;
        return true;
    }

    public void incrementUsage(Voucher voucher) {
        voucher.setUsedCount(voucher.getUsedCount() + 1);
        voucherRepository.save(voucher);
    }
}
