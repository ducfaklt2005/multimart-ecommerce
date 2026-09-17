package com.multimart.model.enums;

public enum PayoutStatus {
    PENDING("Chờ duyệt", "warning"),
    APPROVED("Đã chuyển khoản", "success"),
    REJECTED("Từ chối", "danger");

    private final String label;
    private final String color;

    PayoutStatus(String label, String color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() {
        return label;
    }

    public String getColor() {
        return color;
    }
}
