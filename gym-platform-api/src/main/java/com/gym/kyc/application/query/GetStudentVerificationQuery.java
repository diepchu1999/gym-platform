package com.gym.kyc.application.query;

import com.gym.shared.validation.Validations;

public record GetStudentVerificationQuery(String verificationCode, String keycloakUserId) {
    public static GetStudentVerificationQuery from(String verificationCode, String keycloakUserId) {
        return new GetStudentVerificationQuery(
                Validations.requireText(verificationCode, "verificationCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
