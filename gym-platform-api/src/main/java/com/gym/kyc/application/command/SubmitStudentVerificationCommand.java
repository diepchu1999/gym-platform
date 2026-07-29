package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record SubmitStudentVerificationCommand(
        String memberCode,
        String schoolName,
        String studentCardImageKey,
        String keycloakUserId
) {
    public static SubmitStudentVerificationCommand from(
            String memberCode,
            String schoolName,
            String studentCardImageKey,
            String keycloakUserId
    ) {
        return new SubmitStudentVerificationCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(schoolName, "schoolName"),
                KycCommandValidation.requireObjectKey(studentCardImageKey, "studentCardImageKey"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
