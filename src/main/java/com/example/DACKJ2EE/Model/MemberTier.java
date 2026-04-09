package com.example.DACKJ2EE.Model;

public enum MemberTier {
    BRONZE("Dong"),
    SILVER("Bac"),
    GOLD("Vang"),
    PLATINUM("Platinum");

    private final String displayName;

    MemberTier(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

