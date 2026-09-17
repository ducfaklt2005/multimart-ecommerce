package com.multimart.model;

import com.multimart.model.enums.ProductStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_products_slug", columnList = "slug", unique = true),
        @Index(name = "idx_products_shop", columnList = "shop_id"),
        @Index(name = "idx_products_category", columnList = "category_id"),
        @Index(name = "idx_products_status", columnList = "status")
})
@Getter
@Setter
public class Product extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, unique = true, length = 280)
    private String slug;

    @Column(length = 120)
    private String brand;

    @Column(length = 80)
    private String sku;

    @Column(name = "short_description", length = 500)
    private String shortDescription;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String description;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal price;

    @Column(name = "sale_price", precision = 15, scale = 0)
    private BigDecimal salePrice;

    @Column(nullable = false)
    private int stock = 0;

    @Column(length = 500)
    private String thumbnail;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<ProductImage> images = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;

    @Column(name = "sold_count", nullable = false)
    private long soldCount = 0;

    @Column(name = "view_count", nullable = false)
    private long viewCount = 0;

    @Column(name = "avg_rating", nullable = false)
    private double avgRating = 0d;

    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(name = "ban_reason", length = 500)
    private String banReason;

    // ----- Helpers -----

    public boolean isOnSale() {
        return salePrice != null && price != null && salePrice.compareTo(price) < 0;
    }

    /** Giá thực tế khách phải trả. */
    public BigDecimal getEffectivePrice() {
        return isOnSale() ? salePrice : price;
    }

    public int getDiscountPercent() {
        if (!isOnSale() || price.signum() == 0) return 0;
        return price.subtract(salePrice)
                .multiply(BigDecimal.valueOf(100))
                .divide(price, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public boolean isInStock() {
        return stock > 0;
    }

    public boolean isActive() {
        return status == ProductStatus.ACTIVE;
    }

    public boolean isPurchasable() {
        return isActive() && isInStock() && shop != null && shop.isActive();
    }

    public void addImage(ProductImage image) {
        image.setProduct(this);
        images.add(image);
    }

    public void removeImage(ProductImage image) {
        images.remove(image);
        image.setProduct(null);
    }
}
