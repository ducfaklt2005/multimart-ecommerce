package com.multimart.model.enums;

public enum NotificationType {
    ORDER("bi-bag-check", "primary"),
    SHOP("bi-shop", "info"),
    PROMO("bi-ticket-perforated", "warning"),
    WALLET("bi-wallet2", "success"),
    SYSTEM("bi-megaphone", "secondary");

    private final String icon;
    private final String color;

    NotificationType(String icon, String color) {
        this.icon = icon;
        this.color = color;
    }

    public String getIcon() {
        return icon;
    }

    public String getColor() {
        return color;
    }
}
