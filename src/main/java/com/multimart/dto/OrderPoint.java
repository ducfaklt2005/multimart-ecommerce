package com.multimart.dto;

import com.multimart.model.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Bản ghi đơn hàng rút gọn để tổng hợp biểu đồ doanh thu theo ngày/tháng. */
public record OrderPoint(LocalDateTime createdAt, BigDecimal total, BigDecimal sellerEarnings,
                         BigDecimal commissionAmount, OrderStatus status) {
}
