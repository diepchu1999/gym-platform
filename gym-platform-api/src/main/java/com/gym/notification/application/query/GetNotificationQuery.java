package com.gym.notification.application.query;

import com.gym.shared.validation.Validations;

public record GetNotificationQuery(String notificationCode, String keycloakUserId) {
    public static GetNotificationQuery from(
            String notificationCode,
            String keycloakUserId
    ) {
        return new GetNotificationQuery(
                Validations.requireText(notificationCode, "notificationCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
