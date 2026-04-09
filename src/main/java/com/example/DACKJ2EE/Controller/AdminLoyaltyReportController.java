package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.LoyaltyTransactionType;
import com.example.DACKJ2EE.Repository.LoyaltyTransactionRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/loyalty")
public class AdminLoyaltyReportController {

    private final UserRepository userRepository;
    private final LoyaltyTransactionRepository loyaltyTransactionRepository;

    public AdminLoyaltyReportController(UserRepository userRepository,
                                        LoyaltyTransactionRepository loyaltyTransactionRepository) {
        this.userRepository = userRepository;
        this.loyaltyTransactionRepository = loyaltyTransactionRepository;
    }

    @GetMapping({"", "/reports"})
    public String reports(Model model) {
        model.addAttribute("topUsersByPoints", userRepository.findTop10ByOrderByLoyaltyPointsDesc());
        model.addAttribute("topUsersByLifetime", userRepository.findTop10ByOrderByLoyaltyLifetimePointsDesc());

        long totalIssued = positive(loyaltyTransactionRepository.sumPointsByType(LoyaltyTransactionType.ORDER_EARN));
        long totalRedeemed = Math.abs(negative(loyaltyTransactionRepository.sumPointsByType(LoyaltyTransactionType.ORDER_REDEEM)));
        long totalRefunded = positive(loyaltyTransactionRepository.sumPointsByType(LoyaltyTransactionType.ORDER_REFUND));
        long totalVoucherRedeem = Math.abs(negative(loyaltyTransactionRepository.sumPointsByType(LoyaltyTransactionType.VOUCHER_REDEEM)));

        model.addAttribute("totalIssuedPoints", totalIssued);
        model.addAttribute("totalRedeemedPoints", totalRedeemed);
        model.addAttribute("totalRefundedPoints", totalRefunded);
        model.addAttribute("totalVoucherRedeemPoints", totalVoucherRedeem);

        Double voucherAmount = loyaltyTransactionRepository.sumAmountByType(LoyaltyTransactionType.VOUCHER_REDEEM);
        model.addAttribute("totalVoucherRedeemAmount", voucherAmount != null ? voucherAmount : 0d);

        return "admin/loyalty/reports";
    }

    private long positive(Long value) {
        return value == null ? 0L : Math.max(0L, value);
    }

    private long negative(Long value) {
        return value == null ? 0L : Math.min(0L, value);
    }
}
