package com.multimart.dto;

import com.multimart.model.CartItem;
import com.multimart.model.Shop;

import java.math.BigDecimal;
import java.util.List;

/** Giỏ hàng đã gom nhóm theo shop để hiển thị. */
public record CartView(List<ShopGroup> groups, int totalItems, BigDecimal subtotal) {

    public boolean isEmpty() {
        return groups.isEmpty();
    }

    /** Có sản phẩm nào không mua được (hết hàng / ngừng bán) không. */
    public boolean hasUnavailable() {
        return groups.stream().flatMap(g -> g.items().stream()).anyMatch(i -> !i.isAvailable());
    }

    public record ShopGroup(Shop shop, List<Line> items, BigDecimal subtotal) {
    }

    public record Line(CartItem item, boolean available, String issue) {
        public boolean isAvailable() {
            return available;
        }
    }
}
