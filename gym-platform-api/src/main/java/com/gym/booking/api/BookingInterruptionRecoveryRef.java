package com.gym.booking.api;

import java.time.OffsetDateTime;

public record BookingInterruptionRecoveryRef(
        long id,
        String interruptionCode,
        long bookingId,
        String bookingCode,
        String bookingType,
        long memberId,
        long branchId,
        String reason,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible,
        long createdByStaffId,
        Long reviewedByStaffId,
        OffsetDateTime occurredAt,
        OffsetDateTime reviewedAt,
        String decisionReason,
        String sourceGroupIncidentCode
) {
    public BookingInterruptionRecoveryRef(
            long id,
            String interruptionCode,
            long bookingId,
            String bookingCode,
            String bookingType,
            long memberId,
            long branchId,
            String reason,
            String resolution,
            String approvalStatus,
            boolean restorationEligible,
            boolean refundEligible,
            boolean quotaRestorationEligible,
            long createdByStaffId,
            Long reviewedByStaffId,
            OffsetDateTime occurredAt,
            OffsetDateTime reviewedAt,
            String decisionReason
    ) {
        this(
                id,
                interruptionCode,
                bookingId,
                bookingCode,
                bookingType,
                memberId,
                branchId,
                reason,
                resolution,
                approvalStatus,
                restorationEligible,
                refundEligible,
                quotaRestorationEligible,
                createdByStaffId,
                reviewedByStaffId,
                occurredAt,
                reviewedAt,
                decisionReason,
                null
        );
    }
}
