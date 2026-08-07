package com.gym.booking.api;

public record BookingInterruptionRef(
        String interruptionCode,
        long bookingId,
        String bookingCode,
        String status,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
}
