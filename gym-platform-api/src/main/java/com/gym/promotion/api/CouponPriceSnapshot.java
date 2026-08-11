package com.gym.promotion.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CouponPriceSnapshot(
        long couponId,
        String couponCode,
        BigDecimal subtotalAmount,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        String currency,
        boolean studentEligibilityVerified,
        OffsetDateTime reservationExpiresAt
) {
}
