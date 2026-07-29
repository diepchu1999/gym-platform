package com.gym.kyc.application.command;

import com.gym.shared.validation.Validations;

public record ActivateTrialCommand(
        String memberCode,
        String saleBranchCode,
        String keycloakUserId
) {
    public static ActivateTrialCommand from(
            String memberCode,
            String saleBranchCode,
            String keycloakUserId
    ) {
        return new ActivateTrialCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(saleBranchCode, "saleBranchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
