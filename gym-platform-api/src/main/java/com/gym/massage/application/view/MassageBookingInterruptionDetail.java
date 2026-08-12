package com.gym.massage.application.view;

public record MassageBookingInterruptionDetail(
        String interruptionCode,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean refundEligible,
        boolean recoveryCreditEligible
) {
}
