package com.example.DACKJ2EE.Model;

public enum OrderStatus {
    PENDING,
    PROCESSING,
    SHIPPING,
    COMPLETED,
    CANCELLED;

    public String getDisplayName() {
        return switch (this) {
            case PENDING -> "CHO XU LY";
            case PROCESSING -> "DANG XU LY";
            case SHIPPING -> "DANG GIAO";
            case COMPLETED -> "HOAN THANH";
            case CANCELLED -> "DA HUY";
        };
    }

    public int getProgressStep() {
        return switch (this) {
            case PENDING -> 1;
            case PROCESSING -> 2;
            case SHIPPING -> 3;
            case COMPLETED -> 4;
            case CANCELLED -> 0;
        };
    }
}
