package com.gym.finance.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.util.Locale;

public record CreateInstallmentCommand(
        String orderCode,
        String provider,
        String keycloakUserId
) {
    private static final int PROVIDER_MAX_LENGTH = 40;

    public static CreateInstallmentCommand from(
            String orderCode,
            String provider,
            String keycloakUserId
    ) {
        String normalizedProvider = Validations.requireText(provider, "provider")
                .toUpperCase(Locale.ROOT);
        if (normalizedProvider.length() > PROVIDER_MAX_LENGTH) {
            throw DomainException.validation("provider must not exceed 40 characters");
        }
        if (!normalizedProvider.matches("^[A-Z0-9_-]+$")) {
            throw DomainException.validation(
                    "provider may contain only letters, digits, underscore, and hyphen"
            );
        }
        return new CreateInstallmentCommand(
                Validations.requireText(orderCode, "orderCode"),
                normalizedProvider,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
