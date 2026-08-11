package com.gym.crm.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

final class CrmCommandValidation {
    private CrmCommandValidation() {
    }

    static String required(String value, String field, int maxLength) {
        String normalized = Validations.requireText(value, field);
        if (normalized.length() > maxLength) {
            throw DomainException.validation(field + " must not exceed " + maxLength + " characters");
        }
        return normalized;
    }

    static String optional(String value, String field, int maxLength) {
        String normalized = Validations.trimToNull(value);
        if (normalized != null && normalized.length() > maxLength) {
            throw DomainException.validation(field + " must not exceed " + maxLength + " characters");
        }
        return normalized;
    }
}
