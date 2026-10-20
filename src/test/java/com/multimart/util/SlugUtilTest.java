package com.multimart.util;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlugUtilTest {

    @Test
    void removesVietnameseDiacritics() {
        assertEquals("ao-thun-nam-cotton-dep", SlugUtil.toSlug("Áo thun nam Cotton Đẹp"));
        assertEquals("dien-thoai-phu-kien", SlugUtil.toSlug("Điện thoại & Phụ kiện"));
        assertEquals("iphone-15-pro-max-256gb", SlugUtil.toSlug("  iPhone 15 Pro Max (256GB)! "));
    }

    @Test
    void generatesUniqueSlugWithSuffix() {
        Set<String> existing = Set.of("giay-da", "giay-da-2");
        assertEquals("giay-da-3", SlugUtil.uniqueSlug("Giày da", existing::contains));
        assertEquals("giay-the-thao", SlugUtil.uniqueSlug("Giày thể thao", existing::contains));
    }
}
