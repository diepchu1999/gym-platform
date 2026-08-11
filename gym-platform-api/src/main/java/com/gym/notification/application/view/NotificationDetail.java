package com.gym.notification.application.view;

import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationStatus;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record NotificationDetail(
        String code,
        String branchCode,
        String branchName,
        String memberCode,
        String memberName,
        NotificationChannel channel,
        String templateCode,
        JsonNode payload,
        NotificationStatus status,
        OffsetDateTime scheduledAt,
        OffsetDateTime sentAt,
        OffsetDateTime failedAt,
        int retryCount,
        String lastError,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
