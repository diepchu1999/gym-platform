package com.gym.booking.api;

import java.util.List;

public record BookingOwnedBatchCompletionRequest(
        List<String> bookingCodes,
        String expectedBookingType,
        long staffActorId
) {
    public BookingOwnedBatchCompletionRequest {
        bookingCodes = List.copyOf(bookingCodes);
    }
}
