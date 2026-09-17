package com.multimart.model.enums;

public enum WalletTxType {
    ORDER_EARNING("Doanh thu đơn hàng", true),
    PAYOUT("Rút tiền", false),
    PAYOUT_REFUND("Hoàn lại yêu cầu rút tiền", true),
    ADJUSTMENT("Điều chỉnh", true);

    private final String label;
    private final boolean credit;

    WalletTxType(String label, boolean credit) {
        this.label = label;
        this.credit = credit;
    }

    public String getLabel() {
        return label;
    }

    public boolean isCredit() {
        return credit;
    }
}
