package com.gym.booking.api;

public record BookingOwnedCancellationRequest(
        String bookingCode,
        String expectedBookingType,
        String cancellationOrigin,
        String reason,
        long staffActorId
) {
}
