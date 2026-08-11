package com.gym.messaging.application.port.out;

import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface RelayOutboxEventPort {
    Optional<OutboxEventSource> claimNext(OffsetDateTime now);

    int markPublished(UUID eventId, OffsetDateTime publishedAt);

    Optional<FailureResult> recordFailure(
            UUID eventId,
            OffsetDateTime failedAt,
            String lastError,
            boolean permanent,
            int maxAttempts,
            long initialBackoffSeconds,
            long maxBackoffSeconds
    );

    record OutboxEventSource(
            UUID eventId,
            String aggregateType,
            long aggregateId,
            String eventType,
            JsonNode payload,
            OffsetDateTime occurredAt
    ) {
    }

    record FailureResult(String status, int retryCount, OffsetDateTime nextAttemptAt) {
    }
}
