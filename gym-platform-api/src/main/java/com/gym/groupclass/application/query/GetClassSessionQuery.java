package com.gym.groupclass.application.query;

import com.gym.shared.validation.Validations;

public record GetClassSessionQuery(String sessionCode, String keycloakUserId) {
    public static GetClassSessionQuery from(String sessionCode, String keycloakUserId) {
        return new GetClassSessionQuery(
                Validations.requireText(sessionCode, "sessionCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
