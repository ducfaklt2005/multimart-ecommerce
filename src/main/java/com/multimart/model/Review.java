package com.multimart.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "reviews", uniqueConstraints = {
        @UniqueConstraint(name = "uk_review_user_product_order", columnNames = {"user_id", "product_id", "order_id"})
}, indexes = {
        @Index(name = "idx_reviews_product", columnList = "product_id")
})
@Getter
@Setter
public class Review extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(nullable = false)
    private int rating;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String comment;

    @Lob
    @Column(name = "seller_reply", columnDefinition = "TEXT")
    private String sellerReply;

    @Column(name = "replied_at")
    private LocalDateTime repliedAt;

    public boolean hasReply() {
        return sellerReply != null && !sellerReply.isBlank();
    }
}
