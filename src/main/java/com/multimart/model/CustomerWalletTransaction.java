package com.multimart.model;

import com.multimart.model.enums.CustomerWalletTxType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Biến động số dư ví khách hàng (nạp tiền từ ngân hàng, thanh toán đơn hàng, hoàn tiền hủy đơn).
 */
@Entity
@Table(name = "customer_wallet_transactions", indexes = {
        @Index(name = "idx_cust_wallet_tx_user", columnList = "user_id")
})
@Getter
@Setter
public class CustomerWalletTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CustomerWalletTxType type;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 15, scale = 0)
    private BigDecimal balanceAfter;

    @Column(name = "bank_name", length = 80)
    private String bankName;

    @Column(name = "bank_account", length = 40)
    private String bankAccount;

    @Column(length = 300)
    private String description;

    @Column(length = 40)
    private String reference;
}
