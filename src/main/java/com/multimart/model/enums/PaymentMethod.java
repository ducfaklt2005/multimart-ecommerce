package com.multimart.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentMethod {
    COD("Thanh toán tiền mặt khi nhận hàng (COD)", "bi-cash-coin"),
    WALLET("Thanh toán qua Ví MultiMart", "bi-wallet2"),
    ONLINE("Thanh toán trực tuyến mã QR (VietPay)", "bi-qr-code-scan");

    private final String label;
    private final String icon;
}
