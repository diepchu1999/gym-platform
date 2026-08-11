package com.gym.notification.api;

import java.time.OffsetDateTime;

public record NotificationRef(
        String code,
        NotificationStatus status,
        OffsetDateTime scheduledAt
) {
}
