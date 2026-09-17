package com.multimart.model.enums;

public enum Role {
    ADMIN("Quản trị viên"),
    SELLER("Người bán"),
    CUSTOMER("Khách hàng");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
