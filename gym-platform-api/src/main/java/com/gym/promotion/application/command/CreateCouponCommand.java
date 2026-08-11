package com.gym.promotion.application.command;

import com.gym.promotion.domain.CouponDiscountType;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponPricingPolicy;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Locale;

public record CreateCouponCommand(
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
    public static CreateCouponCommand from(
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
        CouponDiscountType normalizedType = parseDiscountType(discountType);
        BigDecimal normalizedValue = CouponPricingPolicy.calculate(
                BigDecimal.valueOf(100), normalizedType, discountValue
        ).discountAmount();
        validateLimits(usageLimit, perMemberLimit);
        validateWindow(validFrom, validTo);
        return new CreateCouponCommand(
                Validations.requireText(code, "code").toUpperCase(Locale.ROOT),
                Validations.requireText(name, "name"),
                normalizedType,
                normalizedType == CouponDiscountType.PERCENT
                        ? normalizedValue
                        : requireDiscountValue(discountValue),
                parseScope(appliesTo),
                Boolean.TRUE.equals(studentDiscount),
                validFrom,
                validTo,
                usageLimit,
                perMemberLimit,
                Validations.requireText(authorizationBranchCode, "authorizationBranchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    static CouponDiscountType parseDiscountType(String value) {
        try {
            return CouponDiscountType.valueOf(
                    Validations.requireText(value, "discountType").toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            throw DomainException.validation("discountType must be PERCENT or FIXED");
        }
    }

    static CouponScope parseScope(String value) {
        try {
            return CouponScope.valueOf(
                    Validations.requireText(value, "appliesTo").toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            throw DomainException.validation("appliesTo must be PACKAGE, POS, or ALL");
        }
    }

    static BigDecimal requireDiscountValue(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw DomainException.validation("discountValue must be >= 0");
        }
        try {
            return value.setScale(2, java.math.RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation("discountValue must have at most 2 decimal places");
        }
    }

    static void validateLimits(Integer usageLimit, Integer perMemberLimit) {
        if (usageLimit != null && usageLimit <= 0) {
            throw DomainException.validation("usageLimit must be positive when provided");
        }
        if (perMemberLimit == null || perMemberLimit <= 0) {
            throw DomainException.validation("perMemberLimit must be positive");
        }
    }

    static void validateWindow(OffsetDateTime validFrom, OffsetDateTime validTo) {
        if (validFrom != null && validTo != null && !validTo.isAfter(validFrom)) {
            throw DomainException.validation("validTo must be after validFrom");
        }
    }
}
