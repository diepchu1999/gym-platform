package com.gym.pt.application.view;

public record PtBookingInterruptionDetail(
        String interruptionCode,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
}
