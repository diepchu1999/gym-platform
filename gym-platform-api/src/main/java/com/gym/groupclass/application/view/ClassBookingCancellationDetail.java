package com.gym.groupclass.application.view;

public record ClassBookingCancellationDetail(
        String bookingCode,
        String status,
        boolean entitlementRestored
) {
}
