package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Cart;
import com.example.DACKJ2EE.Model.LoyaltyTransaction;
import com.example.DACKJ2EE.Model.LoyaltyTransactionType;
import com.example.DACKJ2EE.Model.MemberTier;
import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderStatus;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Model.Voucher;
import com.example.DACKJ2EE.Repository.LoyaltyTransactionRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import com.example.DACKJ2EE.Repository.VoucherRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class LoyaltyService {

    private final UserRepository userRepository;
    private final VoucherRepository voucherRepository;
    private final LoyaltyTransactionRepository loyaltyTransactionRepository;

    @Value("${app.loyalty.earn-per-vnd:10000}")
    private int earnPerVnd;

    @Value("${app.loyalty.redeem-vnd-per-point:1000}")
    private int redeemVndPerPoint;

    @Value("${app.loyalty.min-payable-after-redeem:10000}")
    private int minPayableAfterRedeem;

    @Value("${app.loyalty.tier.silver-lifetime:500}")
    private int silverLifetimePoints;

    @Value("${app.loyalty.tier.gold-lifetime:1500}")
    private int goldLifetimePoints;

    @Value("${app.loyalty.tier.platinum-lifetime:4000}")
    private int platinumLifetimePoints;

    // Ty le thuong diem them theo hang thanh vien.
    @Value("${app.loyalty.tier.silver-bonus-rate:0.02}")
    private double silverBonusRate;

    @Value("${app.loyalty.tier.gold-bonus-rate:0.05}")
    private double goldBonusRate;

    @Value("${app.loyalty.tier.platinum-bonus-rate:0.08}")
    private double platinumBonusRate;

    // Cau hinh voucher sinh ra tu chuc nang doi diem.
    @Value("${app.loyalty.voucher.default-min-order:0}")
    private double loyaltyVoucherMinOrder;

    @Value("${app.loyalty.voucher.expire-days:30}")
    private int loyaltyVoucherExpireDays;

    public LoyaltyService(UserRepository userRepository,
                          VoucherRepository voucherRepository,
                          LoyaltyTransactionRepository loyaltyTransactionRepository) {
        this.userRepository = userRepository;
        this.voucherRepository = voucherRepository;
        this.loyaltyTransactionRepository = loyaltyTransactionRepository;
    }

    public int estimateEarnPoints(double payableAmount) {
        if (payableAmount <= 0 || earnPerVnd <= 0) {
            return 0;
        }
        return (int) Math.floor(payableAmount / earnPerVnd);
    }

    public int estimateEarnPoints(double payableAmount, MemberTier tier) {
        int base = estimateEarnPoints(payableAmount);
        if (base <= 0) {
            return 0;
        }
        return (int) Math.floor(base * (1.0d + tierBonusRate(tier)));
    }

    public double calculateRedeemDiscount(int points) {
        if (points <= 0 || redeemVndPerPoint <= 0) {
            return 0;
        }
        return (double) points * redeemVndPerPoint;
    }

    public int calculateMaxUsablePoints(User user, Cart cart) {
        if (user == null || cart == null || user.getLoyaltyPoints() <= 0) {
            return 0;
        }

        double total = cart.getTotalPrice();
        double voucherDiscount = cart.getVoucherDiscountAmount();
        double remainingBeforeLoyalty = Math.max(0, total - voucherDiscount);

        // Luon giu lai mot muc thanh toan toi thieu de tranh don hang 0 dong.
        double maxDiscountAllowed = Math.max(0, remainingBeforeLoyalty - minPayableAfterRedeem);
        int maxByOrder = redeemVndPerPoint <= 0 ? 0 : (int) Math.floor(maxDiscountAllowed / redeemVndPerPoint);
        return Math.max(0, Math.min(user.getLoyaltyPoints(), maxByOrder));
    }

    public RedeemResult applyPointsToCart(User user, Cart cart, int requestedPoints) {
        if (user == null) {
            return new RedeemResult(false, "Vui long dang nhap de su dung diem.", 0, 0);
        }

        if (requestedPoints <= 0) {
            cart.clearLoyaltyDiscount();
            return new RedeemResult(false, "So diem khong hop le.", 0, 0);
        }

        int maxUsable = calculateMaxUsablePoints(user, cart);
        if (maxUsable <= 0) {
            cart.clearLoyaltyDiscount();
            return new RedeemResult(false, "Don hang chua du dieu kien doi diem hoac ban khong du diem.", 0, 0);
        }

        int pointsToUse = Math.min(requestedPoints, maxUsable);
        double discount = calculateRedeemDiscount(pointsToUse);
        cart.applyLoyaltyDiscount(pointsToUse, discount);

        return new RedeemResult(
                true,
                "Da ap dung " + pointsToUse + " diem loyalty.",
                pointsToUse,
                discount
        );
    }

    @Transactional
    public void recordOrderRedeem(Order order) {
        if (order == null || order.getUser() == null) {
            return;
        }

        int used = Math.max(0, order.getLoyaltyPointsUsed());
        if (used <= 0) {
            return;
        }

        User user = userRepository.findById(order.getUser().getId()).orElse(null);
        if (user == null) {
            return;
        }

        createTransaction(
                user,
                order,
                LoyaltyTransactionType.ORDER_REDEEM,
                -used,
                order.getLoyaltyDiscountAmount(),
                "Doi diem giam gia cho don #" + order.getId()
        );
    }

    @Transactional
    public void handleOrderStatusChanged(Order order, OrderStatus oldStatus, OrderStatus newStatus) {
        if (order == null || order.getUser() == null || oldStatus == newStatus) {
            return;
        }

        User user = userRepository.findById(order.getUser().getId()).orElse(null);
        if (user == null) {
            return;
        }

        // Chi cong diem mot lan khi don chuyen sang COMPLETED lan dau.
        if (newStatus == OrderStatus.COMPLETED && oldStatus != OrderStatus.COMPLETED) {
            int base = estimateEarnPoints(order.getTotal());
            int earned = estimateEarnPoints(order.getTotal(), user.getMemberTier());

            if (order.getLoyaltyPointsEarned() <= 0 && earned > 0) {
                user.setLoyaltyPoints(user.getLoyaltyPoints() + earned);
                user.setLoyaltyLifetimePoints(user.getLoyaltyLifetimePoints() + earned);
                order.setLoyaltyPointsEarned(earned);

                String note = "Cong diem don #" + order.getId();
                if (earned > base) {
                    note += " (bonus hang " + user.getMemberTier().getDisplayName() + ")";
                }

                createTransaction(
                        user,
                        order,
                        LoyaltyTransactionType.ORDER_EARN,
                        earned,
                        order.getTotal(),
                        note
                );
            }
        }

        // Neu don bi huy, hoan lai diem da dung (neu co).
        if (newStatus == OrderStatus.CANCELLED && oldStatus != OrderStatus.CANCELLED) {
            int used = Math.max(0, order.getLoyaltyPointsUsed());
            if (used > 0 && !order.isLoyaltyRefunded()) {
                user.setLoyaltyPoints(user.getLoyaltyPoints() + used);
                order.setLoyaltyRefunded(true);

                createTransaction(
                        user,
                        order,
                        LoyaltyTransactionType.ORDER_REFUND,
                        used,
                        order.getLoyaltyDiscountAmount(),
                        "Hoan diem do huy don #" + order.getId()
                );
            }
        }

        user.setMemberTier(resolveTier(user.getLoyaltyLifetimePoints()));
        userRepository.save(user);
    }

    @Transactional
    public RedeemVoucherResult redeemPointsToVoucher(String username, int pointsToRedeem) {
        if (username == null || username.isBlank()) {
            return new RedeemVoucherResult(false, "Vui long dang nhap.", null);
        }

        if (pointsToRedeem <= 0) {
            return new RedeemVoucherResult(false, "So diem doi voucher khong hop le.", null);
        }

        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return new RedeemVoucherResult(false, "Khong tim thay tai khoan.", null);
        }

        if (user.getLoyaltyPoints() < pointsToRedeem) {
            return new RedeemVoucherResult(false, "Ban khong du diem de doi voucher.", null);
        }

        double discountAmount = calculateRedeemDiscount(pointsToRedeem);
        if (discountAmount <= 0) {
            return new RedeemVoucherResult(false, "Khong the tao voucher voi so diem nay.", null);
        }

        Voucher voucher = new Voucher();
        voucher.setCode(generateLoyaltyVoucherCode(username));
        voucher.setDescription("Voucher doi tu loyalty point");
        voucher.setDiscountType("AMOUNT");
        voucher.setDiscountValue(discountAmount);
        voucher.setMinOrderAmount(loyaltyVoucherMinOrder);
        voucher.setExpirationDate(LocalDate.now().plusDays(Math.max(1, loyaltyVoucherExpireDays)));
        voucher.setUsageLimit(1);
        voucher.setPerUserLimit(1);
        voucher.setLoyaltyVoucher(true);
        voucher.setOwnerUsername(username);
        voucher.setLoyaltyPointsCost(pointsToRedeem);
        voucherRepository.save(voucher);

        user.setLoyaltyPoints(user.getLoyaltyPoints() - pointsToRedeem);
        userRepository.save(user);

        createTransaction(
                user,
                null,
                LoyaltyTransactionType.VOUCHER_REDEEM,
                -pointsToRedeem,
                discountAmount,
                "Doi " + pointsToRedeem + " diem lay voucher " + voucher.getCode()
        );

        return new RedeemVoucherResult(true, "Doi voucher thanh cong: " + voucher.getCode(), voucher.getCode());
    }

    public List<LoyaltyTransaction> getRecentTransactions(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }
        return loyaltyTransactionRepository.findTop50ByUser_UsernameOrderByCreatedAtDesc(username);
    }

    public MemberTier resolveTier(int lifetimePoints) {
        if (lifetimePoints >= platinumLifetimePoints) {
            return MemberTier.PLATINUM;
        }
        if (lifetimePoints >= goldLifetimePoints) {
            return MemberTier.GOLD;
        }
        if (lifetimePoints >= silverLifetimePoints) {
            return MemberTier.SILVER;
        }
        return MemberTier.BRONZE;
    }

    private void createTransaction(User user,
                                   Order order,
                                   LoyaltyTransactionType type,
                                   int pointsDelta,
                                   double amount,
                                   String description) {
        // Ghi log bien dong diem de phuc vu doi soat va bao cao.
        LoyaltyTransaction tx = new LoyaltyTransaction();
        tx.setUser(user);
        tx.setOrder(order);
        tx.setType(type);
        tx.setPointsDelta(pointsDelta);
        tx.setBalanceAfter(user.getLoyaltyPoints());
        tx.setAmount(amount);
        tx.setDescription(description);
        loyaltyTransactionRepository.save(tx);
    }

    private String generateLoyaltyVoucherCode(String username) {
        String prefix = username.length() >= 4 ? username.substring(0, 4).toUpperCase() : username.toUpperCase();
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "LP" + prefix + random;
    }

    private double tierBonusRate(MemberTier tier) {
        if (tier == null) {
            return 0;
        }
        return switch (tier) {
            case SILVER -> silverBonusRate;
            case GOLD -> goldBonusRate;
            case PLATINUM -> platinumBonusRate;
            default -> 0;
        };
    }

    public record RedeemResult(boolean success, String message, int pointsUsed, double discountAmount) {
    }

    public record RedeemVoucherResult(boolean success, String message, String voucherCode) {
    }
}

