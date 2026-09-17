package com.multimart.model;

import com.multimart.model.enums.WalletTxType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Lịch sử biến động số dư ví của shop.
 */
@Entity
@Table(name = "wallet_transactions", indexes = {
        @Index(name = "idx_wallet_shop", columnList = "shop_id")
})
@Getter
@Setter
public class WalletTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WalletTxType type;

    /** Luôn dương; chiều cộng/trừ do {@link WalletTxType#isCredit()} quyết định. */
    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 15, scale = 0)
    private BigDecimal balanceAfter;

    @Column(length = 255)
    private String description;

    /** Mã đơn hàng / mã yêu cầu rút tiền liên quan. */
    @Column(length = 60)
    private String reference;
}
