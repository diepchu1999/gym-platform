package com.gym.equipment.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class EquipmentCommandValidation {
    private EquipmentCommandValidation() {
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

    static BigDecimal optionalCost(BigDecimal value) {
        if (value == null) {
            return null;
        }
        if (value.signum() < 0) {
            throw DomainException.validation("cost must be >= 0");
        }
        try {
            BigDecimal normalized = value.setScale(2, RoundingMode.UNNECESSARY);
            if (normalized.precision() > 14) {
                throw DomainException.validation("cost exceeds NUMERIC(14,2)");
            }
            return normalized;
        } catch (ArithmeticException exception) {
            throw DomainException.validation("cost must have at most 2 decimal places");
        }
    }
}
