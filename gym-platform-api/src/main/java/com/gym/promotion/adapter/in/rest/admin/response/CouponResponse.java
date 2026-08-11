package com.gym.promotion.adapter.in.rest.admin.response;

import com.gym.promotion.application.view.CouponDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CouponResponse(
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
    public static CouponResponse from(CouponDetail detail) {
        return new CouponResponse(
                detail.code(), detail.name(), detail.discountType(), detail.discountValue(),
                detail.appliesTo(), detail.studentDiscount(), detail.validFrom(),
                detail.validTo(), detail.usageLimit(), detail.usedCount(),
                detail.perMemberLimit(), detail.status(), detail.createdAt(), detail.updatedAt()
        );
    }
}
