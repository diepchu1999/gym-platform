package com.gym.messaging.adapter.in.rest.admin.response;

import com.gym.messaging.application.view.OutboxRelaySummary;

import java.time.OffsetDateTime;

public record OutboxRelaySummaryResponse(
        long pendingCount,
        long dueCount,
        long failedCount,
        long publishedCount,
        OffsetDateTime oldestPendingAt
) {
    public static OutboxRelaySummaryResponse from(OutboxRelaySummary summary) {
        return new OutboxRelaySummaryResponse(
                summary.pendingCount(), summary.dueCount(), summary.failedCount(),
                summary.publishedCount(), summary.oldestPendingAt()
        );
    }
}
