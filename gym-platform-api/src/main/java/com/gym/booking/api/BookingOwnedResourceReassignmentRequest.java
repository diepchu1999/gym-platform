package com.gym.booking.api;

public record BookingOwnedResourceReassignmentRequest(
        String bookingCode,
        String expectedBookingType,
        String reason,
        BookingResourceRef currentResource,
        BookingResourceRef replacementResource,
        long staffActorId
) {
}
