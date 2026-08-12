package com.gym.groupclass.application.command;

import com.gym.shared.validation.Validations;

public record InterruptClassSessionCommand(
        String sessionCode,
        String reason,
        String keycloakUserId
) {
    public static InterruptClassSessionCommand from(
            String sessionCode,
            String reason,
            String keycloakUserId
    ) {
        return new InterruptClassSessionCommand(
                Validations.requireText(sessionCode, "sessionCode"),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
