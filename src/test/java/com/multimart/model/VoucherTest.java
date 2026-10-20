package com.multimart.model;

import com.multimart.model.enums.DiscountType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class VoucherTest {

    private Voucher percent(int value, Integer max, int min) {
        Voucher v = new Voucher();
        v.setCode("TEST");
        v.setDiscountType(DiscountType.PERCENT);
        v.setDiscountValue(BigDecimal.valueOf(value));
        v.setMaxDiscount(max == null ? null : BigDecimal.valueOf(max));
        v.setMinOrderValue(BigDecimal.valueOf(min));
        v.setStartAt(LocalDateTime.now().minusDays(1));
        v.setEndAt(LocalDateTime.now().plusDays(1));
        v.setQuantity(10);
        return v;
    }

    @Test
    void percentDiscountIsCappedByMaxDiscount() {
        Voucher v = percent(10, 50_000, 200_000);
        assertEquals(new BigDecimal("30000"), v.computeDiscount(new BigDecimal("300000")));
        assertEquals(new BigDecimal("50000"), v.computeDiscount(new BigDecimal("2000000")));
    }

    @Test
    void returnsZeroWhenBelowMinimumOrderValue() {
        Voucher v = percent(10, 50_000, 200_000);
        assertEquals(BigDecimal.ZERO, v.computeDiscount(new BigDecimal("150000")));
    }

    @Test
    void fixedDiscountNeverExceedsOrderValue() {
        Voucher v = new Voucher();
        v.setDiscountType(DiscountType.FIXED);
        v.setDiscountValue(BigDecimal.valueOf(50_000));
        v.setMinOrderValue(BigDecimal.ZERO);
        assertEquals(new BigDecimal("30000"), v.computeDiscount(new BigDecimal("30000")));
        assertEquals(new BigDecimal("50000"), v.computeDiscount(new BigDecimal("80000")));
    }

    @Test
    void usabilityDependsOnTimeWindowAndQuantity() {
        Voucher v = percent(10, null, 0);
        assertTrue(v.isUsableNow());
        v.setUsedCount(10);
        assertFalse(v.isUsableNow());
        v.setUsedCount(0);
        v.setEndAt(LocalDateTime.now().minusHours(1));
        assertTrue(v.isExpired());
        assertFalse(v.isUsableNow());
    }
}
