package com.gym.payment.application.query;

import com.gym.shared.validation.Validations;

public record GetOrderQuery(String orderCode, String keycloakUserId) {
    public static GetOrderQuery from(String orderCode, String keycloakUserId) {
        return new GetOrderQuery(
                Validations.requireText(orderCode, "orderCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
