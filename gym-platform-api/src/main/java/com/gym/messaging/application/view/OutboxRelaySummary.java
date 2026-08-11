package com.gym.messaging.application.view;

import java.time.OffsetDateTime;

public record OutboxRelaySummary(
        long pendingCount,
        long dueCount,
        long failedCount,
        long publishedCount,
        OffsetDateTime oldestPendingAt
) {
}
