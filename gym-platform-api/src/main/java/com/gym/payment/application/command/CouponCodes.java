package com.gym.payment.application.command;

import com.gym.shared.validation.Validations;

import java.util.Locale;

final class CouponCodes {
    private CouponCodes() {
    }

    static String normalizeOptional(String value) {
        return value == null
                ? null
                : Validations.requireText(value, "couponCode").toUpperCase(Locale.ROOT);
    }

    static String fingerprintValue(String value) {
        return value == null ? "<none>" : value;
    }
}
