package com.gym.recovery.application.view;

import java.time.OffsetDateTime;
import java.util.List;

public record GroupInterruptionRecoveryView(
        String incidentCode,
        String classSessionCode,
        String branchCode,
        String reason,
        String approvalStatus,
        int affectedBookings,
        int pendingBookings,
        OffsetDateTime occurredAt,
        List<InterruptionRecoveryView> interruptions
) {
}
