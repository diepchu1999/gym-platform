package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record SubmitKycRequestCommand(
        String memberCode,
        String normalizedIdentityNumber,
        String frontImageKey,
        String backImageKey,
        String keycloakUserId
) {
    public static SubmitKycRequestCommand from(
            String memberCode,
            String identityNumber,
            String frontImageKey,
            String backImageKey,
            String keycloakUserId
    ) {
        return new SubmitKycRequestCommand(
                Validations.requireText(memberCode, "memberCode"),
                KycCommandValidation.normalizeCccd(identityNumber),
                KycCommandValidation.requireObjectKey(frontImageKey, "frontImageKey"),
                KycCommandValidation.requireObjectKey(backImageKey, "backImageKey"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
