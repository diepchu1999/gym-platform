package com.gym.inventory.application.query;

import com.gym.shared.validation.Validations;

public record GetInventoryResourceQuery(
        String resourceCode,
        String branchCode,
        String keycloakUserId
) {
    public static GetInventoryResourceQuery from(
            String resourceCode,
            String branchCode,
            String keycloakUserId
    ) {
        return new GetInventoryResourceQuery(
                Validations.requireText(resourceCode, "resourceCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
