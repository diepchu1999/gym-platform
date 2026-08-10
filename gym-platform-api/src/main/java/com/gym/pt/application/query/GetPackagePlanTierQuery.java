package com.gym.pt.application.query;

import com.gym.shared.validation.Validations;

public record GetPackagePlanTierQuery(String packagePlanCode, String keycloakUserId) {
    public static GetPackagePlanTierQuery from(
            String packagePlanCode,
            String keycloakUserId
    ) {
        return new GetPackagePlanTierQuery(
                Validations.requireText(packagePlanCode, "packagePlanCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
