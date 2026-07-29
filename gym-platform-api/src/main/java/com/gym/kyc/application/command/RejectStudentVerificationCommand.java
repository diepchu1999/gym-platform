package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record RejectStudentVerificationCommand(
        String verificationCode,
        String keycloakUserId
) {
    public static RejectStudentVerificationCommand from(
            String verificationCode,
            String keycloakUserId
    ) {
        return new RejectStudentVerificationCommand(
                Validations.requireText(verificationCode, "verificationCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
