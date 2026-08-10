package com.gym.booking.api;

public record BookingOwnedInterruptionRequest(
        String bookingCode,
        String expectedBookingType,
        String reason,
        long staffActorId
) {
}
