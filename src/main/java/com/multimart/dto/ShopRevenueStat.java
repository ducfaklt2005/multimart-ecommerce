package com.multimart.dto;

import java.math.BigDecimal;

/** Thống kê doanh thu theo shop (dùng trong JPQL constructor expression). */
public record ShopRevenueStat(Long shopId, String shopName, String slug, String logo, Long orderCount, BigDecimal revenue, BigDecimal commission) {
}
