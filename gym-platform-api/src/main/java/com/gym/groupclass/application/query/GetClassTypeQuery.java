package com.gym.groupclass.application.query;

import com.gym.shared.validation.Validations;

public record GetClassTypeQuery(String typeCode, String branchCode, String keycloakUserId) {
    public static GetClassTypeQuery from(
            String typeCode,
            String branchCode,
            String keycloakUserId
    ) {
        return new GetClassTypeQuery(
                Validations.requireText(typeCode, "typeCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
