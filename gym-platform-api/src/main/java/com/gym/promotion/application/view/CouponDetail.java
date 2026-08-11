package com.gym.promotion.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CouponDetail(
        String code,
        String name,
        String discountType,
        BigDecimal discountValue,
        String appliesTo,
        boolean studentDiscount,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        Integer usageLimit,
        int usedCount,
        int perMemberLimit,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
