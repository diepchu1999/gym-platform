package com.gym.kyc.application.query;

import com.gym.shared.validation.Validations;

public record GetKycRequestQuery(String requestCode, String keycloakUserId) {
    public static GetKycRequestQuery from(String requestCode, String keycloakUserId) {
        return new GetKycRequestQuery(
                Validations.requireText(requestCode, "requestCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
