package com.gym.messaging.adapter.in.rest.admin.response;

import com.gym.messaging.application.view.OutboxEventDetail;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OutboxEventResponse(
        UUID eventId,
        String aggregateType,
        String eventType,
        Integer eventVersion,
        String status,
        OffsetDateTime occurredAt,
        OffsetDateTime publishedAt,
        int retryCount,
        OffsetDateTime nextAttemptAt,
        OffsetDateTime lastAttemptAt,
        OffsetDateTime failedAt,
        String lastError,
        OffsetDateTime createdAt
) {
    public static OutboxEventResponse from(OutboxEventDetail detail) {
        return new OutboxEventResponse(
                detail.eventId(), detail.aggregateType(), detail.eventType(),
                detail.eventVersion(), detail.status().name(), detail.occurredAt(),
                detail.publishedAt(), detail.retryCount(), detail.nextAttemptAt(),
                detail.lastAttemptAt(), detail.failedAt(), detail.lastError(), detail.createdAt()
        );
    }
}
