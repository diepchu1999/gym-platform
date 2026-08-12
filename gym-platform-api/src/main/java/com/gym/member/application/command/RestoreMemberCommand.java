package com.gym.member.application.command;

import com.gym.shared.validation.Validations;

public record RestoreMemberCommand(String reason, String keycloakUserId) {
    public static RestoreMemberCommand from(String reason, String keycloakUserId) {
        return new RestoreMemberCommand(
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
