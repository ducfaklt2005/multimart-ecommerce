package com.multimart.model;

import com.multimart.model.enums.PayoutStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Yêu cầu rút tiền của shop, do admin duyệt.
 */
@Entity
@Table(name = "payouts")
@Getter
@Setter
public class Payout extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal amount;

    @Column(name = "bank_name", nullable = false, length = 100)
    private String bankName;

    @Column(name = "bank_account_number", nullable = false, length = 50)
    private String bankAccountNumber;

    @Column(name = "bank_account_name", nullable = false, length = 120)
    private String bankAccountName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayoutStatus status = PayoutStatus.PENDING;

    @Column(length = 300)
    private String note;

    @Column(name = "admin_note", length = 300)
    private String adminNote;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    public String getCode() {
        return "PO" + String.format("%06d", getId() == null ? 0 : getId());
    }
}
