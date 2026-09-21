package com.multimart.dto;

import java.math.BigDecimal;

/** Thống kê sản phẩm bán chạy (dùng trong JPQL constructor expression). */
public record TopProductStat(Long productId, String name, String slug, String thumbnail, Long quantity, BigDecimal revenue) {
}
