package com.gym.groupclass.application.query;

import com.gym.shared.validation.Validations;

public record ListClassBookingsQuery(String sessionCode, String keycloakUserId) {
    public static ListClassBookingsQuery from(String sessionCode, String keycloakUserId) {
        return new ListClassBookingsQuery(
                Validations.requireText(sessionCode, "sessionCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
