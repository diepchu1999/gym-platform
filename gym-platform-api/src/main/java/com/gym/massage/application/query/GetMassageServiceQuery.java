package com.gym.massage.application.query;

import com.gym.shared.validation.Validations;

public record GetMassageServiceQuery(
        String serviceCode,
        String branchCode,
        String keycloakUserId
) {
    public static GetMassageServiceQuery from(
            String serviceCode,
            String branchCode,
            String keycloakUserId
    ) {
        return new GetMassageServiceQuery(
                Validations.requireText(serviceCode, "serviceCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
