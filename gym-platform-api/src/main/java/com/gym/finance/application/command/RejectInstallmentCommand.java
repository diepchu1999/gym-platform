package com.gym.finance.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record RejectInstallmentCommand(
        String applicationCode,
        String reason,
        String keycloakUserId
) {
    private static final int REASON_MAX_LENGTH = 1000;

    public static RejectInstallmentCommand from(
            String applicationCode,
            String reason,
            String keycloakUserId
    ) {
        String normalizedReason = Validations.requireText(reason, "reason");
        if (normalizedReason.length() > REASON_MAX_LENGTH) {
            throw DomainException.validation("reason must not exceed 1000 characters");
        }
        return new RejectInstallmentCommand(
                Validations.requireText(applicationCode, "applicationCode"),
                normalizedReason,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
