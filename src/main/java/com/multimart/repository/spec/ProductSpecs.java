package com.multimart.repository.spec;

import com.multimart.dto.ProductFilter;
import com.multimart.model.Product;
import com.multimart.model.Shop;
import com.multimart.model.enums.ProductStatus;
import com.multimart.model.enums.ShopStatus;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Xây dựng truy vấn động cho trang danh sách / tìm kiếm sản phẩm.
 */
public final class ProductSpecs {

    private ProductSpecs() {
    }

    public static Specification<Product> publicCatalog(ProductFilter f, List<Long> categoryIds) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<Product, Shop> shop = root.join("shop", JoinType.INNER);

            predicates.add(cb.equal(root.get("status"), ProductStatus.ACTIVE));
            predicates.add(cb.equal(shop.get("status"), ShopStatus.ACTIVE));

            if (f.hasKeyword()) {
                String kw = "%" + f.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), kw),
                        cb.like(cb.lower(cb.coalesce(root.get("brand"), "")), kw),
                        cb.like(cb.lower(shop.get("name")), kw)
                ));
            }
            if (categoryIds != null && !categoryIds.isEmpty()) {
                predicates.add(root.get("category").get("id").in(categoryIds));
            }
            if (f.getShopId() != null) {
                predicates.add(cb.equal(shop.get("id"), f.getShopId()));
            }
            Expression<BigDecimal> effectivePrice = cb.coalesce(root.get("salePrice"), root.get("price"));
            if (f.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(effectivePrice, f.getMinPrice()));
            }
            if (f.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(effectivePrice, f.getMaxPrice()));
            }
            if (f.getRating() != null && f.getRating() > 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("avgRating"), f.getRating().doubleValue()));
            }
            if (Boolean.TRUE.equals(f.getOnSale())) {
                predicates.add(cb.isNotNull(root.get("salePrice")));
            }

            // Không áp dụng ORDER BY cho count query (MySQL ONLY_FULL_GROUP_BY sẽ báo lỗi)
            if (query != null && !Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                query.orderBy(orders(f.getSort(), root, cb, effectivePrice));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static List<Order> orders(String sort, Root<Product> root, CriteriaBuilder cb, Expression<BigDecimal> price) {
        String s = sort == null ? "newest" : sort;
        return switch (s) {
            case "price_asc" -> List.of(cb.asc(price), cb.desc(root.get("id")));
            case "price_desc" -> List.of(cb.desc(price), cb.desc(root.get("id")));
            case "best_selling" -> List.of(cb.desc(root.get("soldCount")), cb.desc(root.get("id")));
            case "rating" -> List.of(cb.desc(root.get("avgRating")), cb.desc(root.get("reviewCount")), cb.desc(root.get("id")));
            case "popular" -> List.of(cb.desc(root.get("viewCount")), cb.desc(root.get("id")));
            case "discount" -> List.of(cb.desc(cb.diff(root.get("price"), price)), cb.desc(root.get("id")));
            default -> List.of(cb.desc(root.get("id")));
        };
    }
}
