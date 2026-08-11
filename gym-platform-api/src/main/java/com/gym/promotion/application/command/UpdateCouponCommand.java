package com.gym.promotion.application.command;

import com.gym.promotion.domain.CouponDiscountType;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponPricingPolicy;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UpdateCouponCommand(
        String code,
        String name,
        CouponDiscountType discountType,
        BigDecimal discountValue,
        CouponScope appliesTo,
        boolean studentDiscount,
        OffsetDateTime validFrom,
        OffsetDateTime validTo,
        Integer usageLimit,
        int perMemberLimit,
        String authorizationBranchCode,
        String keycloakUserId
) {
    public static UpdateCouponCommand from(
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
            String authorizationBranchCode,
            String keycloakUserId
    ) {
        CouponDiscountType normalizedType = CreateCouponCommand.parseDiscountType(discountType);
        BigDecimal normalizedValue = normalizedType == CouponDiscountType.PERCENT
                ? CouponPricingPolicy.calculate(
                        BigDecimal.valueOf(100), normalizedType, discountValue
                ).discountAmount()
                : CreateCouponCommand.requireDiscountValue(discountValue);
        CreateCouponCommand.validateLimits(usageLimit, perMemberLimit);
        CreateCouponCommand.validateWindow(validFrom, validTo);
        return new UpdateCouponCommand(
                Validations.requireText(code, "code").toUpperCase(java.util.Locale.ROOT),
                Validations.requireText(name, "name"),
                normalizedType,
                normalizedValue,
                CreateCouponCommand.parseScope(appliesTo),
                Boolean.TRUE.equals(studentDiscount),
                validFrom,
                validTo,
                usageLimit,
                perMemberLimit,
                Validations.requireText(authorizationBranchCode, "authorizationBranchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
