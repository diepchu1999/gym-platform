package com.gym.recovery.adapter.in.rest.response;

import com.gym.recovery.application.view.InterruptionRecoveryView;

import java.time.OffsetDateTime;

public record InterruptionRecoveryResponse(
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
        RefundResponse refund
) {
    public static InterruptionRecoveryResponse fromDomain(InterruptionRecoveryView view) {
        return new InterruptionRecoveryResponse(
                view.interruptionCode(),
                view.bookingCode(),
                view.bookingType(),
                view.memberCode(),
                view.branchCode(),
                view.reason(),
                view.resolution(),
                view.approvalStatus(),
                view.restorationEligible(),
                view.refundEligible(),
                view.quotaRestorationEligible(),
                view.decisionReason(),
                view.occurredAt(),
                view.reviewedAt(),
                view.refund() == null ? null : RefundResponse.fromDomain(view.refund())
        );
    }
}
