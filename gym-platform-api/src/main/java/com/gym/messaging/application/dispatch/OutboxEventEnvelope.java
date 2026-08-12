package com.gym.messaging.application.dispatch;

import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OutboxEventEnvelope(
        UUID eventId,
        String aggregateType,
        long aggregateId,
        String eventType,
        int eventVersion,
        JsonNode payload,
        OffsetDateTime occurredAt
) {
}
