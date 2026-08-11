package com.gym.promotion.domain;

import com.gym.shared.error.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CouponPricingPolicy {
    private static final int MONEY_SCALE = 2;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private CouponPricingPolicy() {
    }

    public static PriceBreakdown calculate(
            BigDecimal subtotal,
            CouponDiscountType discountType,
            BigDecimal discountValue
    ) {
        BigDecimal normalizedSubtotal = requireMoney(subtotal, "subtotalAmount");
        BigDecimal normalizedValue = requireMoney(discountValue, "discountValue");
        if (discountType == CouponDiscountType.PERCENT
                && normalizedValue.compareTo(ONE_HUNDRED) > 0) {
            throw DomainException.validation("Percentage discount must not exceed 100");
        }
        BigDecimal rawDiscount = discountType == CouponDiscountType.PERCENT
                ? normalizedSubtotal.multiply(normalizedValue)
                        .divide(ONE_HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP)
                : normalizedValue;
        BigDecimal discount = rawDiscount.min(normalizedSubtotal)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        return new PriceBreakdown(
                normalizedSubtotal,
                discount,
                normalizedSubtotal.subtract(discount)
        );
    }

    private static BigDecimal requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw DomainException.validation(field + " must be >= 0");
        }
        try {
            return value.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(field + " must have at most 2 decimal places");
        }
    }

    public record PriceBreakdown(
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal totalAmount
    ) {
    }
}
