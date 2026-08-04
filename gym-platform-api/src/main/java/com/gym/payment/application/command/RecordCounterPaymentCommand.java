package com.gym.payment.application.command;

import com.gym.payment.domain.PaymentMethod;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record RecordCounterPaymentCommand(
        String orderCode,
        PaymentMethod paymentMethod,
        String idempotencyKey,
        String keycloakUserId
) {
    private static final int IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public static RecordCounterPaymentCommand from(
            String orderCode,
            String paymentMethod,
            String idempotencyKey,
            String keycloakUserId
    ) {
        PaymentMethod method = Enums.requireStrict(
                PaymentMethod.class,
                "paymentMethod",
                paymentMethod
        );
        if (!method.isCounter()) {
            throw DomainException.validation(
                    "paymentMethod must be COUNTER_CASH or COUNTER_CARD"
            );
        }
        String normalizedIdempotencyKey = Validations.requireText(
                idempotencyKey,
                "Idempotency-Key"
        );
        if (normalizedIdempotencyKey.length() > IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw DomainException.validation("Idempotency-Key must not exceed 100 characters");
        }
        return new RecordCounterPaymentCommand(
                Validations.requireText(orderCode, "orderCode"),
                method,
                normalizedIdempotencyKey,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
