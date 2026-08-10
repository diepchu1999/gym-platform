package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

public record MapPackagePlanTierCommand(
        String packagePlanCode,
        String trainerTierCode,
        String keycloakUserId
) {
    public static MapPackagePlanTierCommand from(
            String packagePlanCode,
            String trainerTierCode,
            String keycloakUserId
    ) {
        return new MapPackagePlanTierCommand(
                Validations.requireText(packagePlanCode, "packagePlanCode"),
                Validations.requireText(trainerTierCode, "trainerTierCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
