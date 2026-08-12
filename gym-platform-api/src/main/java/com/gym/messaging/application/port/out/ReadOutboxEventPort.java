package com.gym.messaging.application.port.out;

import com.gym.messaging.domain.OutboxEventStatus;
import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ReadOutboxEventPort {
    RelaySummarySource summary(OffsetDateTime now);

    Optional<OutboxEventSource> findByEventId(UUID eventId);

    PageResponse<OutboxEventSource> search(SearchCriteria criteria);

    record SearchCriteria(
            OutboxEventStatus status,
            String aggregateType,
            String eventType,
            OffsetDateTime occurredFrom,
            OffsetDateTime occurredTo,
            int pageIndex,
            int size
    ) {
    }

    record RelaySummarySource(
            long pendingCount,
            long dueCount,
            long failedCount,
            long publishedCount,
            OffsetDateTime oldestPendingAt
    ) {
    }

    record OutboxEventSource(
            long id,
            UUID eventId,
            String aggregateType,
            long aggregateId,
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
}
