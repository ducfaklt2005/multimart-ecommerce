package com.multimart.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Bộ lọc trang danh sách sản phẩm (bind từ query string) kèm helper sinh URL giữ nguyên các lọc khác. */
@Getter
@Setter
public class ProductFilter {

    private String keyword;
    private String category;
    private Long shopId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer rating;
    private Boolean onSale;
    private String sort = "newest";
    private int page = 0;
    private int size = 24;

    public boolean hasKeyword() {
        return keyword != null && !keyword.isBlank();
    }

    public boolean isEmptyFilter() {
        return !hasKeyword() && category == null && shopId == null && minPrice == null && maxPrice == null
                && rating == null && (onSale == null || !onSale);
    }

    public boolean isSaleOnly() {
        return Boolean.TRUE.equals(onSale);
    }

    // ---------- Sinh query string (dùng trong Thymeleaf) ----------

    private String build(String keyword, String category, BigDecimal minPrice, BigDecimal maxPrice,
                         Integer rating, Boolean onSale, String sort) {
        List<String> parts = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) parts.add("keyword=" + URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8));
        if (category != null && !category.isBlank()) parts.add("category=" + URLEncoder.encode(category, StandardCharsets.UTF_8));
        if (minPrice != null) parts.add("minPrice=" + minPrice.toPlainString());
        if (maxPrice != null) parts.add("maxPrice=" + maxPrice.toPlainString());
        if (rating != null && rating > 0) parts.add("rating=" + rating);
        if (Boolean.TRUE.equals(onSale)) parts.add("onSale=true");
        if (sort != null && !sort.isBlank() && !"newest".equals(sort)) parts.add("sort=" + sort);
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }

    public String query() {
        return build(keyword, category, minPrice, maxPrice, rating, onSale, sort);
    }

    public String withSort(String newSort) {
        return build(keyword, category, minPrice, maxPrice, rating, onSale, newSort);
    }

    public String withCategory(String slug) {
        return build(keyword, slug, minPrice, maxPrice, rating, onSale, sort);
    }

    public String withRating(Integer newRating) {
        return build(keyword, category, minPrice, maxPrice, newRating, onSale, sort);
    }

    public String withPrice(BigDecimal min, BigDecimal max) {
        return build(keyword, category, min, max, rating, onSale, sort);
    }

    public String toggleSale() {
        return build(keyword, category, minPrice, maxPrice, rating, isSaleOnly() ? null : Boolean.TRUE, sort);
    }

    public String clearAll() {
        return build(keyword, null, null, null, null, null, sort);
    }
}
