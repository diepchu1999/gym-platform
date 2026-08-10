package com.gym.pt.application.view;

public record PtBookingCancellationDetail(
        String bookingCode,
        String status,
        boolean entitlementRestored
) {
}
