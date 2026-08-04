package com.gym.payment.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.Locale;

public record InitiateOnlinePaymentCommand(
        String orderCode,
        String provider,
        String idempotencyKey,
        String keycloakUserId
) {
    private static final int PROVIDER_MAX_LENGTH = 40;
    private static final int IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public static InitiateOnlinePaymentCommand from(
            String orderCode,
            String provider,
            String idempotencyKey,
            String keycloakUserId
    ) {
        String normalizedProvider = Validations.requireText(provider, "provider")
                .toUpperCase(Locale.ROOT);
        if (normalizedProvider.length() > PROVIDER_MAX_LENGTH) {
            throw DomainException.validation("provider must not exceed 40 characters");
        }
        String normalizedIdempotencyKey = Validations.requireText(
                idempotencyKey,
                "Idempotency-Key"
        );
        if (normalizedIdempotencyKey.length() > IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw DomainException.validation("Idempotency-Key must not exceed 100 characters");
        }
        return new InitiateOnlinePaymentCommand(
                Validations.requireText(orderCode, "orderCode"),
                normalizedProvider,
                normalizedIdempotencyKey,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
