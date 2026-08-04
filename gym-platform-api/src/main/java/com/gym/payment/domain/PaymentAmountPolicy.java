package com.gym.payment.domain;

import com.gym.shared.error.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PaymentAmountPolicy {
    private static final int PRECISION = 14;
    private static final int SCALE = 2;

    private PaymentAmountPolicy() {
    }

    public static BigDecimal requireExactMatch(
            BigDecimal expectedAmount,
            String expectedCurrency,
            BigDecimal actualAmount,
            String actualCurrency
    ) {
        BigDecimal expected = requireMoney(expectedAmount, "expectedAmount");
        BigDecimal actual = requireMoney(actualAmount, "actualAmount");
        String expectedCode = requireCurrency(expectedCurrency, "expectedCurrency");
        String actualCode = requireCurrency(actualCurrency, "actualCurrency");
        if (expected.compareTo(actual) != 0 || !expectedCode.equals(actualCode)) {
            throw DomainException.validation("Payment amount or currency does not match the order");
        }
        return expected;
    }

    private static BigDecimal requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw DomainException.validation(field + " must be >= 0");
        }
        BigDecimal normalized;
        try {
            normalized = value.setScale(SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(field + " must have at most 2 decimal places");
        }
        if (normalized.precision() > PRECISION) {
            throw DomainException.validation(field + " exceeds NUMERIC(14,2)");
        }
        return normalized;
    }

    private static String requireCurrency(String value, String field) {
        if (value == null || !value.matches("^[A-Z]{3}$")) {
            throw DomainException.validation(field + " must be a 3-letter ISO code");
        }
        return value;
    }
}
