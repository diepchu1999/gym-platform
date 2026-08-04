package com.gym.finance.application.command;

import com.gym.shared.validation.Validations;

public record InstallmentActionCommand(
        String applicationCode,
        String keycloakUserId
) {
    public static InstallmentActionCommand from(
            String applicationCode,
            String keycloakUserId
    ) {
        return new InstallmentActionCommand(
                Validations.requireText(applicationCode, "applicationCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
