package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record RejectKycRequestCommand(
        String requestCode,
        String reason,
        String keycloakUserId
) {
    public static RejectKycRequestCommand from(
            String requestCode,
            String reason,
            String keycloakUserId
    ) {
        return new RejectKycRequestCommand(
                Validations.requireText(requestCode, "requestCode"),
                Validations.requireText(reason, "reason"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
