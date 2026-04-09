package com.example.DACKJ2EE.Model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class Cart {

    private final Map<String, CartItem> items = new LinkedHashMap<>();
    private Voucher voucher;

    // Thong tin loyalty duoc luu theo session gio hang.
    private int loyaltyPointsUsed;
    private double loyaltyDiscountAmount;

    public Collection<CartItem> getItems() {
        return items.values();
    }

    public int getTotalQuantity() {
        return items.values().stream().mapToInt(CartItem::getQuantity).sum();
    }

    public double getTotalPrice() {
        return items.values().stream().mapToDouble(CartItem::getSubtotal).sum();
    }

    public void addProduct(Product product, int quantity, String size) {
        String key = product.getId() + "_" + size;
        CartItem existing = items.get(key);
        if (existing == null) {
            items.put(key, new CartItem(product, quantity, size));
            return;
        }
        existing.setQuantity(existing.getQuantity() + quantity);
    }

    public void updateQuantity(Long productId, String size, int quantity) {
        String key = productId + "_" + size;
        if (quantity <= 0) {
            items.remove(key);
            return;
        }

        CartItem existing = items.get(key);
        if (existing != null) {
            existing.setQuantity(quantity);
        }
    }

    public int getQuantityOf(Long productId, String size) {
        String key = productId + "_" + size;
        CartItem item = items.get(key);
        return item == null ? 0 : item.getQuantity();
    }

    public void remove(Long productId, String size) {
        String key = productId + "_" + size;
        items.remove(key);
    }

    public void clear() {
        items.clear();
        voucher = null;
        loyaltyPointsUsed = 0;
        loyaltyDiscountAmount = 0;
    }

    public void setVoucher(Voucher voucher) {
        this.voucher = voucher;
    }

    public Voucher getVoucher() {
        return voucher;
    }

    public int getLoyaltyPointsUsed() {
        return loyaltyPointsUsed;
    }

    public double getLoyaltyDiscountAmount() {
        return loyaltyDiscountAmount;
    }

    public void applyLoyaltyDiscount(int pointsUsed, double discountAmount) {
        this.loyaltyPointsUsed = Math.max(pointsUsed, 0);
        this.loyaltyDiscountAmount = Math.max(discountAmount, 0);
    }

    public void clearLoyaltyDiscount() {
        this.loyaltyPointsUsed = 0;
        this.loyaltyDiscountAmount = 0;
    }

    public double getVoucherDiscountAmount() {
        if (voucher == null) {
            return 0;
        }
        double total = getTotalPrice();
        if (total < voucher.getMinOrderAmount()) {
            return 0;
        }

        if ("PERCENTAGE".equalsIgnoreCase(voucher.getDiscountType())) {
            return total * (voucher.getDiscountValue() / 100);
        } else if ("AMOUNT".equalsIgnoreCase(voucher.getDiscountType())) {
            return Math.min(total, voucher.getDiscountValue());
        }
        return 0;
    }

    public double getDiscountAmount() {
        return getVoucherDiscountAmount();
    }

    public double getTotalDiscountAmount() {
        // Tong giam gia khong duoc vuot qua tong tien don.
        return Math.min(getTotalPrice(), getVoucherDiscountAmount() + loyaltyDiscountAmount);
    }

    public double getTotalPriceAfterDiscount() {
        return Math.max(0, getTotalPrice() - getTotalDiscountAmount());
    }
}
