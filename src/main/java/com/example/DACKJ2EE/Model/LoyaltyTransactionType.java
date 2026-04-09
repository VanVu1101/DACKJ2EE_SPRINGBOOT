package com.example.DACKJ2EE.Model;

public enum LoyaltyTransactionType {
    ORDER_EARN("Cộng điểm đơn hàng"),
    ORDER_REDEEM("Trừ điểm khi đặt hàng"),
    ORDER_REFUND("Hoàn điểm do hủy đơn"),
    VOUCHER_REDEEM("Đổi điểm lấy voucher");

    private final String displayName;

    LoyaltyTransactionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
