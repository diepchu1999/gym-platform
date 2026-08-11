package com.gym.messaging.application.view;

import com.gym.messaging.domain.OutboxEventStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OutboxEventDetail(
        UUID eventId,
        String aggregateType,
        String eventType,
        Integer eventVersion,
        OutboxEventStatus status,
        OffsetDateTime occurredAt,
        OffsetDateTime publishedAt,
        int retryCount,
        OffsetDateTime nextAttemptAt,
        OffsetDateTime lastAttemptAt,
        OffsetDateTime failedAt,
        String lastError,
        OffsetDateTime createdAt
) {
}
