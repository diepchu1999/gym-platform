package com.gym.recovery.adapter.in.rest.response;

import com.gym.recovery.application.view.GroupInterruptionRecoveryView;

import java.time.OffsetDateTime;
import java.util.List;

public record GroupInterruptionRecoveryResponse(
        String incidentCode,
        String classSessionCode,
        String branchCode,
        String reason,
        String approvalStatus,
        int affectedBookings,
        int pendingBookings,
        OffsetDateTime occurredAt,
        List<InterruptionRecoveryResponse> interruptions
) {
    public static GroupInterruptionRecoveryResponse fromDomain(
            GroupInterruptionRecoveryView view
    ) {
        return new GroupInterruptionRecoveryResponse(
                view.incidentCode(),
                view.classSessionCode(),
                view.branchCode(),
                view.reason(),
                view.approvalStatus(),
                view.affectedBookings(),
                view.pendingBookings(),
                view.occurredAt(),
                view.interruptions().stream()
                        .map(InterruptionRecoveryResponse::fromDomain)
                        .toList()
        );
    }
}
