package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record ApproveKycRequestCommand(String requestCode, String keycloakUserId) {
    public static ApproveKycRequestCommand from(String requestCode, String keycloakUserId) {
        return new ApproveKycRequestCommand(
                Validations.requireText(requestCode, "requestCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
