package com.gym.inventory.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

final class InventoryCommandValidation {
    private static final int MONEY_PRECISION = 14;
    private static final int MONEY_SCALE = 2;

    private InventoryCommandValidation() {
    }

    static String requiredText(String value, String field, int maxLength) {
        String normalized = Validations.requireText(value, field);
        if (normalized.length() > maxLength) {
            throw DomainException.validation(
                    field + " must not exceed " + maxLength + " characters"
            );
        }
        return normalized;
    }

    static String optionalText(String value, String field, int maxLength) {
        String normalized = Validations.trimToNull(value);
        if (normalized != null && normalized.length() > maxLength) {
            throw DomainException.validation(
                    field + " must not exceed " + maxLength + " characters"
            );
        }
        return normalized;
    }

    static BigDecimal nonNegativeMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw DomainException.validation(field + " must be >= 0");
        }
        BigDecimal normalized;
        try {
            normalized = value.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(field + " must have at most 2 decimal places");
        }
        if (normalized.precision() > MONEY_PRECISION) {
            throw DomainException.validation(field + " exceeds NUMERIC(14,2)");
        }
        return normalized;
    }

    static String currencyOrVnd(String value) {
        String normalized = value == null || value.isBlank()
                ? "VND"
                : value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("^[A-Z]{3}$")) {
            throw DomainException.validation("currency must contain exactly 3 letters");
        }
        return normalized;
    }
}
