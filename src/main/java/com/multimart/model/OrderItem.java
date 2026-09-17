package com.multimart.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Dòng sản phẩm trong đơn. Lưu snapshot tên/giá/ảnh tại thời điểm mua để không bị ảnh hưởng khi shop sửa sản phẩm.
 */
@Entity
@Table(name = "order_items")
@Getter
@Setter
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_slug", length = 280)
    private String productSlug;

    @Column(name = "product_thumbnail", length = 500)
    private String productThumbnail;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 0)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 0)
    private BigDecimal lineTotal;

    @Column(nullable = false)
    private boolean reviewed = false;
}
