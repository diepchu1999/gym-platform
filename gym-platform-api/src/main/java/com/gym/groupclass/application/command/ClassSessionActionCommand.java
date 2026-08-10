package com.gym.groupclass.application.command;

import com.gym.shared.validation.Validations;

public record ClassSessionActionCommand(String sessionCode, String keycloakUserId) {
    public static ClassSessionActionCommand from(String sessionCode, String keycloakUserId) {
        return new ClassSessionActionCommand(
                Validations.requireText(sessionCode, "sessionCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
