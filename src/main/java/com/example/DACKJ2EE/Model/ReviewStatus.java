package com.example.DACKJ2EE.Model;

public enum ReviewStatus {
    PENDING,
    APPROVED,
    HIDDEN;

    public String getDisplayName() {
        return switch (this) {
            case PENDING -> "CHO DUYET";
            case APPROVED -> "DA DUYET";
            case HIDDEN -> "DA AN";
        };
    }
}

