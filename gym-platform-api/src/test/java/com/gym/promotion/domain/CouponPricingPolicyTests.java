package com.gym.promotion.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CouponPricingPolicyTests {
    @Test
    void percentageDiscountIsCalculatedFromServerSubtotal() {
        CouponPricingPolicy.PriceBreakdown price = CouponPricingPolicy.calculate(
                new BigDecimal("1000000.00"),
                CouponDiscountType.PERCENT,
                new BigDecimal("20.00")
        );

        assertEquals(new BigDecimal("200000.00"), price.discountAmount());
        assertEquals(new BigDecimal("800000.00"), price.totalAmount());
    }

    @Test
    void fixedDiscountNeverMakesTheOrderNegative() {
        CouponPricingPolicy.PriceBreakdown price = CouponPricingPolicy.calculate(
                new BigDecimal("100000.00"),
                CouponDiscountType.FIXED,
                new BigDecimal("150000.00")
        );

        assertEquals(new BigDecimal("100000.00"), price.discountAmount());
        assertEquals(new BigDecimal("0.00"), price.totalAmount());
    }
}
