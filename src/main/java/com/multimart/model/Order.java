package com.multimart.model;

import com.multimart.model.enums.OrderStatus;
import com.multimart.model.enums.PaymentMethod;
import com.multimart.model.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Đơn hàng. Mỗi lần thanh toán giỏ hàng sẽ tách thành nhiều đơn, mỗi đơn thuộc một shop,
 * và được gom bằng {@link #checkoutGroup}.
 */
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_code", columnList = "code", unique = true),
        @Index(name = "idx_orders_customer", columnList = "customer_id"),
        @Index(name = "idx_orders_shop", columnList = "shop_id"),
        @Index(name = "idx_orders_status", columnList = "status"),
        @Index(name = "idx_orders_group", columnList = "checkout_group")
})
@Getter
@Setter
public class Order extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "checkout_group", nullable = false, length = 40)
    private String checkoutGroup;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC, id ASC")
    private List<OrderStatusHistory> statusHistory = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "shipping_fee", nullable = false, precision = 15, scale = 0)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal discount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "voucher_code", length = 50)
    private String voucherCode;

    @Column(length = 500)
    private String note;

    @Column(name = "recipient_name", nullable = false, length = 120)
    private String recipientName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(name = "shipping_address", nullable = false, length = 500)
    private String shippingAddress;

    /** Tỷ lệ hoa hồng sàn (%) tại thời điểm đặt hàng. */
    @Column(name = "commission_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionRate = BigDecimal.ZERO;

    @Column(name = "commission_amount", nullable = false, precision = 15, scale = 0)
    private BigDecimal commissionAmount = BigDecimal.ZERO;

    /** Số tiền người bán thực nhận (sau khi trừ hoa hồng). */
    @Column(name = "seller_earnings", nullable = false, precision = 15, scale = 0)
    private BigDecimal sellerEarnings = BigDecimal.ZERO;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Column(name = "cancelled_by", length = 20)
    private String cancelledBy;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    // ----- Helpers -----

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
    }

    public void addHistory(OrderStatus status, String note, String actor) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrder(this);
        h.setStatus(status);
        h.setNote(note);
        h.setActor(actor);
        statusHistory.add(h);
    }

    public int getItemCount() {
        return items.stream().mapToInt(OrderItem::getQuantity).sum();
    }

    public boolean canCustomerCancel() {
        return status == OrderStatus.PENDING;
    }

    public boolean canSellerCancel() {
        return status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED;
    }

    public boolean canConfirm() {
        return status == OrderStatus.PENDING;
    }

    public boolean canShip() {
        return status == OrderStatus.CONFIRMED;
    }

    public boolean canDeliver() {
        return status == OrderStatus.SHIPPING;
    }

    public boolean canComplete() {
        return status == OrderStatus.DELIVERED;
    }

    public boolean canReview() {
        return status == OrderStatus.COMPLETED && items.stream().anyMatch(i -> !i.isReviewed());
    }

    public boolean isPaid() {
        return paymentStatus == PaymentStatus.PAID;
    }

    public boolean isAwaitingOnlinePayment() {
        return paymentMethod == PaymentMethod.ONLINE
                && paymentStatus == PaymentStatus.UNPAID
                && status == OrderStatus.PENDING;
    }
}
