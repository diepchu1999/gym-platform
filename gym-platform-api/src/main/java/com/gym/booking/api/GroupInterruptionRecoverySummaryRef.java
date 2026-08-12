package com.gym.booking.api;

import java.time.OffsetDateTime;

public record GroupInterruptionRecoverySummaryRef(
        String incidentCode,
        long branchId,
        String approvalStatus,
        int affectedBookings,
        int pendingBookings,
        OffsetDateTime occurredAt
) {
}
