package com.gym.kyc.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.Locale;

final class KycCommandValidation {
    private static final int CCCD_LENGTH = 12;
    private static final int MAX_OBJECT_KEY_LENGTH = 255;

    private KycCommandValidation() {
    }

    static String normalizeCccd(String value) {
        String raw = Validations.requireText(value, "identityNumber");
        String normalized = raw.replaceAll("[\\s-]", "");
        if (!normalized.matches("\\d{" + CCCD_LENGTH + "}")) {
            throw DomainException.validation("identityNumber must contain exactly 12 digits");
        }
        return normalized;
    }

    static String requireObjectKey(String value, String field) {
        String key = Validations.requireText(value, field);
        if (key.length() > MAX_OBJECT_KEY_LENGTH) {
            throw DomainException.validation(field + " must be at most 255 characters");
        }
        String lowerCaseKey = key.toLowerCase(Locale.ROOT);
        if (lowerCaseKey.startsWith("http://") || lowerCaseKey.startsWith("https://")) {
            throw DomainException.validation(field + " must be an object key, not a public URL");
        }
        return key;
    }
}
