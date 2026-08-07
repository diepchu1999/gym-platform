package com.gym.privateroom.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Locale;

final class PrivateRoomCommandValidation {
    private PrivateRoomCommandValidation() {
    }

    static String requireName(String value) {
        String name = Validations.requireText(value, "name");
        if (name.length() > 100) {
            throw DomainException.validation("name must be at most 100 characters");
        }
        return name;
    }

    static BigDecimal requireHourlyPrice(BigDecimal value) {
        if (value == null) {
            throw DomainException.validation("hourlyPrice is required");
        }
        if (value.signum() < 0) {
            throw DomainException.validation("hourlyPrice must be >= 0");
        }
        return value;
    }

    static String currencyOrVnd(String value) {
        String normalized = Validations.trimToNull(value);
        String currency = normalized == null
                ? "VND"
                : normalized.toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(currency);
            return currency;
        } catch (IllegalArgumentException exception) {
            throw DomainException.validation("currency is invalid: " + value);
        }
    }
}
