package com.gym.massage.api;

public record MassagePaidBookingRef(
        long bookingId,
        String bookingCode,
        String status
) {
}
