package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record ApproveStudentVerificationCommand(
        String verificationCode,
        OffsetDateTime expiredAt,
        String keycloakUserId
) {
    public static ApproveStudentVerificationCommand from(
            String verificationCode,
            String expiredAt,
            String keycloakUserId
    ) {
        return new ApproveStudentVerificationCommand(
                Validations.requireText(verificationCode, "verificationCode"),
                Validations.optionalDateTime(expiredAt, "expiredAt"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
