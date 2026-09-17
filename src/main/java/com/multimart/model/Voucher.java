package com.multimart.model;

import com.multimart.model.enums.DiscountType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Mã giảm giá. {@code shop == null} nghĩa là voucher toàn sàn (do admin tạo),
 * ngược lại là voucher của riêng shop.
 */
@Entity
@Table(name = "vouchers", indexes = {
        @Index(name = "idx_vouchers_code", columnList = "code", unique = true)
})
@Getter
@Setter
public class Voucher extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private DiscountType discountType = DiscountType.PERCENT;

    /** % nếu PERCENT, số tiền (VND) nếu FIXED. */
    @Column(name = "discount_value", nullable = false, precision = 15, scale = 0)
    private BigDecimal discountValue = BigDecimal.ZERO;

    @Column(name = "max_discount", precision = 15, scale = 0)
    private BigDecimal maxDiscount;

    @Column(name = "min_order_value", nullable = false, precision = 15, scale = 0)
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    @Column(nullable = false)
    private int quantity = 100;

    @Column(name = "used_count", nullable = false)
    private int usedCount = 0;

    @Column(name = "per_user_limit", nullable = false)
    private int perUserLimit = 1;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Column(nullable = false)
    private boolean active = true;

    public boolean isPlatform() {
        return shop == null;
    }

    public int getRemaining() {
        return Math.max(0, quantity - usedCount);
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(endAt);
    }

    public boolean isNotStarted() {
        return LocalDateTime.now().isBefore(startAt);
    }

    public boolean isUsableNow() {
        LocalDateTime now = LocalDateTime.now();
        return active && !now.isBefore(startAt) && !now.isAfter(endAt) && usedCount < quantity;
    }

    /** Tính số tiền giảm trên một giá trị đơn. Trả về 0 nếu không đạt điều kiện tối thiểu. */
    public BigDecimal computeDiscount(BigDecimal base) {
        if (base == null || base.signum() <= 0) return BigDecimal.ZERO;
        if (minOrderValue != null && base.compareTo(minOrderValue) < 0) return BigDecimal.ZERO;
        BigDecimal discount;
        if (discountType == DiscountType.PERCENT) {
            discount = base.multiply(discountValue).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            if (maxDiscount != null && maxDiscount.signum() > 0 && discount.compareTo(maxDiscount) > 0) {
                discount = maxDiscount;
            }
        } else {
            discount = discountValue;
        }
        return discount.min(base).max(BigDecimal.ZERO);
    }

    /** Mô tả ngắn hiển thị cho khách: "Giảm 10% tối đa 50.000₫ cho đơn từ 200.000₫". */
    public String getSummary() {
        StringBuilder sb = new StringBuilder("Giảm ");
        if (discountType == DiscountType.PERCENT) {
            sb.append(discountValue.stripTrailingZeros().toPlainString()).append('%');
            if (maxDiscount != null && maxDiscount.signum() > 0) {
                sb.append(" tối đa ").append(formatMoney(maxDiscount));
            }
        } else {
            sb.append(formatMoney(discountValue));
        }
        if (minOrderValue != null && minOrderValue.signum() > 0) {
            sb.append(" cho đơn từ ").append(formatMoney(minOrderValue));
        }
        return sb.toString();
    }

    private static String formatMoney(BigDecimal v) {
        return String.format("%,d", v.longValue()).replace(',', '.') + "₫";
    }
}
