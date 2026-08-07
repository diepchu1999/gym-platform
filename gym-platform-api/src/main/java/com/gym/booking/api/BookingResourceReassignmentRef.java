package com.gym.booking.api;

public record BookingResourceReassignmentRef(
        String interruptionCode,
        long bookingId,
        String bookingCode,
        String status,
        BookingResourceRef previousResource,
        BookingResourceRef replacementResource
) {
}
