package com.gym.payment.application.query;

import com.gym.shared.validation.Validations;

public record GetPaymentQuery(String paymentCode, String keycloakUserId) {
    public static GetPaymentQuery from(String paymentCode, String keycloakUserId) {
        return new GetPaymentQuery(
                Validations.requireText(paymentCode, "paymentCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
