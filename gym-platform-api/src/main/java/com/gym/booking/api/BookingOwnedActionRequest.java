package com.gym.booking.api;

public record BookingOwnedActionRequest(
        String bookingCode,
        String expectedBookingType,
        long staffActorId
) {
}
