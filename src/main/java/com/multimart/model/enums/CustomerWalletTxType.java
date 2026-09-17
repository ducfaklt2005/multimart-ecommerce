package com.multimart.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CustomerWalletTxType {
    TOPUP("Nạp tiền từ ngân hàng", true, "bi-arrow-down-left-circle", "success"),
    PAYMENT("Thanh toán đơn hàng", false, "bi-bag-check", "danger"),
    REFUND("Hoàn tiền hủy đơn", true, "bi-arrow-counterclockwise", "info");

    private final String label;
    private final boolean credit;
    private final String icon;
    private final String color;
}
