package com.gym.promotion.adapter.in.rest.admin.request;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CreateCouponRequest(
        String code,
        String name,
        String discountType,
        BigDecimal discountValue,
        String appliesTo,
        Boolean studentDiscount,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        Integer usageLimit,
        Integer perMemberLimit,
        String authorizationBranchCode
) {
}
