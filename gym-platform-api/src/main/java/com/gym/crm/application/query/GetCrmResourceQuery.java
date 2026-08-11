package com.gym.crm.application.query;

import com.gym.shared.validation.Validations;

public record GetCrmResourceQuery(String code, String keycloakUserId) {
    public static GetCrmResourceQuery from(String code, String keycloakUserId) {
        return new GetCrmResourceQuery(
                Validations.requireText(code, "code"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
