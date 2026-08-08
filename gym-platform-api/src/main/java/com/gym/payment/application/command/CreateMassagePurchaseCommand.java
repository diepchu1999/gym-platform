package com.gym.payment.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CreateMassagePurchaseCommand(
        String bookingCode,
        String idempotencyKey,
        String requestFingerprint,
        String keycloakUserId
) {
    private static final int IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public static CreateMassagePurchaseCommand from(
            String bookingCode,
            String idempotencyKey,
            String keycloakUserId
    ) {
        String normalizedBookingCode = Validations.requireText(
                bookingCode,
                "bookingCode"
        );
        String normalizedIdempotencyKey = Validations.requireText(
                idempotencyKey,
                "Idempotency-Key"
        );
        if (normalizedIdempotencyKey.length() > IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw DomainException.validation(
                    "Idempotency-Key must not exceed 100 characters"
            );
        }
        return new CreateMassagePurchaseCommand(
                normalizedBookingCode,
                normalizedIdempotencyKey,
                MassagePurchaseFingerprint.hash(normalizedBookingCode),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
