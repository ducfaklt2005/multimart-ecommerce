package com.multimart.model.enums;

public enum OrderStatus {
    PENDING("Chờ xác nhận", "warning", "bi-hourglass-split"),
    CONFIRMED("Đã xác nhận", "info", "bi-check2-circle"),
    SHIPPING("Đang giao hàng", "primary", "bi-truck"),
    DELIVERED("Đã giao hàng", "success", "bi-box-seam"),
    COMPLETED("Hoàn thành", "success", "bi-patch-check"),
    CANCELLED("Đã hủy", "danger", "bi-x-circle");

    private final String label;
    private final String color;
    private final String icon;

    OrderStatus(String label, String color, String icon) {
        this.label = label;
        this.color = color;
        this.icon = icon;
    }

    public String getLabel() {
        return label;
    }

    public String getColor() {
        return color;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
