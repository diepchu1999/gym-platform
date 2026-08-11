package com.gym.promotion.api;

import com.gym.staff.api.StaffPrincipalRef;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CouponApplicationRequest(
        String couponCode,
        long memberId,
        long orderId,
        String orderCode,
        long branchId,
        CouponTarget target,
        BigDecimal subtotalAmount,
        String currency,
        StaffPrincipalRef appliedBy,
        OffsetDateTime appliedAt
) {
}
