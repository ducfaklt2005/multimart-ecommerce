package com.multimart.dto;

import com.multimart.model.CartItem;
import com.multimart.model.Shop;
import com.multimart.model.Voucher;

import java.math.BigDecimal;
import java.util.List;

/** Kết quả tính toán trang thanh toán: từng shop + tổng cộng + trạng thái voucher. */
public record CheckoutPreview(List<Group> groups,
                              BigDecimal subtotal,
                              BigDecimal shippingTotal,
                              BigDecimal discountTotal,
                              BigDecimal grandTotal,
                              Voucher voucher,
                              String voucherMessage,
                              boolean voucherApplied) {

    public int totalItems() {
        return groups.stream().mapToInt(g -> g.items().stream().mapToInt(CartItem::getQuantity).sum()).sum();
    }

    public record Group(Shop shop, List<CartItem> items, BigDecimal subtotal, BigDecimal shippingFee,
                        BigDecimal discount, BigDecimal total, boolean freeShip) {
    }
}
