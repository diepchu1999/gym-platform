package com.gym.booking.api;

public record BookingCancellationRef(
        long id,
        String code,
        String status,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
}
