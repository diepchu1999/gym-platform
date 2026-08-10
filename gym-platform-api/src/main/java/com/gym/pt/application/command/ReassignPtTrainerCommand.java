package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

public record ReassignPtTrainerCommand(
        String bookingCode,
        String replacementTrainerCode,
        String keycloakUserId
) {
    public static ReassignPtTrainerCommand from(
            String bookingCode,
            String replacementTrainerCode,
            String keycloakUserId
    ) {
        return new ReassignPtTrainerCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Validations.requireText(replacementTrainerCode, "replacementTrainerCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
