package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record RequestKycResubmissionCommand(
        String requestCode,
        String reason,
        String keycloakUserId
) {
    public static RequestKycResubmissionCommand from(
            String requestCode,
            String reason,
            String keycloakUserId
    ) {
        return new RequestKycResubmissionCommand(
                Validations.requireText(requestCode, "requestCode"),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
