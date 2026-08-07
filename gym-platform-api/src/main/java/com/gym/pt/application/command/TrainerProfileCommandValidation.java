package com.gym.pt.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.util.Locale;

final class TrainerProfileCommandValidation {
    private TrainerProfileCommandValidation() {
    }

    static String optionalSpecialties(String value) {
        return Validations.trimToNull(value);
    }

    static BigDecimal requireReferencePrice(BigDecimal value) {
        if (value == null) {
            throw DomainException.validation("pricePerSession is required");
        }
        if (value.signum() < 0) {
            throw DomainException.validation("pricePerSession must be >= 0");
        }
        return value;
    }

    static String requireCurrency(String value) {
        String currency = Validations.requireText(value, "currency")
                .toUpperCase(Locale.ROOT);
        if (!currency.matches("[A-Z]{3}")) {
            throw DomainException.validation("currency must contain exactly 3 letters");
        }
        return currency;
    }
}
