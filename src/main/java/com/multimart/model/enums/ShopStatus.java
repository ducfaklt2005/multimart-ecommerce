package com.multimart.model.enums;

public enum ShopStatus {
    PENDING("Chờ duyệt", "warning"),
    ACTIVE("Đang hoạt động", "success"),
    SUSPENDED("Tạm khóa", "danger"),
    REJECTED("Bị từ chối", "secondary");

    private final String label;
    private final String color;

    ShopStatus(String label, String color) {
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
