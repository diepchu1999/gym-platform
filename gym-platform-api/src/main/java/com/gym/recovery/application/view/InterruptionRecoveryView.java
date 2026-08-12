package com.gym.recovery.application.view;

import java.time.OffsetDateTime;

public record InterruptionRecoveryView(
        String interruptionCode,
        String bookingCode,
        String bookingType,
        String memberCode,
        String branchCode,
        String reason,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible,
        String decisionReason,
        OffsetDateTime occurredAt,
        OffsetDateTime reviewedAt,
        RefundView refund
) {
}
