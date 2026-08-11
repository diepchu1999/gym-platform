package com.gym.notification.adapter.in.rest.admin.response;

import com.gym.notification.application.view.NotificationDetail;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record NotificationResponse(
        String code,
        String branchCode,
        String branchName,
        String memberCode,
        String memberName,
        String channel,
        String templateCode,
        JsonNode payload,
        String status,
        OffsetDateTime scheduledAt,
        OffsetDateTime sentAt,
        OffsetDateTime failedAt,
        int retryCount,
        String lastError,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static NotificationResponse fromDomain(NotificationDetail detail) {
        return new NotificationResponse(
                detail.code(),
                detail.branchCode(),
                detail.branchName(),
                detail.memberCode(),
                detail.memberName(),
                detail.channel().name(),
                detail.templateCode(),
                detail.payload(),
                detail.status().name(),
                detail.scheduledAt(),
                detail.sentAt(),
                detail.failedAt(),
                detail.retryCount(),
                detail.lastError(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
