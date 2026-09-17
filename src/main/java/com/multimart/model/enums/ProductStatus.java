package com.multimart.model.enums;

public enum ProductStatus {
    ACTIVE("Đang bán", "success"),
    HIDDEN("Đang ẩn", "secondary"),
    BANNED("Bị khóa", "danger");

    private final String label;
    private final String color;

    ProductStatus(String label, String color) {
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
