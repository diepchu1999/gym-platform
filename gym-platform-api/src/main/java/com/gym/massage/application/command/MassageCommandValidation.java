package com.gym.massage.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.util.Locale;

final class MassageCommandValidation {
    private MassageCommandValidation() {
    }

    static String requireServiceName(String value) {
        return requireName(value, 150);
    }

    static String requireRoomName(String value) {
        return requireName(value, 100);
    }

    private static String requireName(String value, int maxLength) {
        String name = Validations.requireText(value, "name");
        if (name.length() > maxLength) {
            throw DomainException.validation(
                    "name must be at most " + maxLength + " characters"
            );
        }
        return name;
    }

    static BigDecimal requirePrice(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw DomainException.validation("price must be >= 0");
        }
        return value;
    }

    static String currencyOrVnd(String value) {
        String currency = Validations.trimToNull(value);
        if (currency == null) {
            return "VND";
        }
        currency = currency.toUpperCase(Locale.ROOT);
        if (!currency.matches("[A-Z]{3}")) {
            throw DomainException.validation("currency must be a 3-letter code");
        }
        return currency;
    }
}
