package com.gym.contract.application.query;

import com.gym.shared.validation.Validations;

public record GetContractQuery(String contractCode, String keycloakUserId) {
    public static GetContractQuery from(String contractCode, String keycloakUserId) {
        return new GetContractQuery(
                Validations.requireText(contractCode, "contractCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
