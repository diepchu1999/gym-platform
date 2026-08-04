package com.gym.finance.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record ApproveInstallmentCommand(
        String applicationCode,
        String providerApplicationCode,
        String keycloakUserId
) {
    private static final int PROVIDER_APPLICATION_CODE_MAX_LENGTH = 100;

    public static ApproveInstallmentCommand from(
            String applicationCode,
            String providerApplicationCode,
            String keycloakUserId
    ) {
        String normalizedProviderCode = Validations.requireText(
                providerApplicationCode,
                "providerApplicationCode"
        );
        if (normalizedProviderCode.length() > PROVIDER_APPLICATION_CODE_MAX_LENGTH) {
            throw DomainException.validation(
                    "providerApplicationCode must not exceed 100 characters"
            );
        }
        return new ApproveInstallmentCommand(
                Validations.requireText(applicationCode, "applicationCode"),
                normalizedProviderCode,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
