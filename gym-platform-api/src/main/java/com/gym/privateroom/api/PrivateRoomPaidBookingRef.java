package com.gym.privateroom.api;

public record PrivateRoomPaidBookingRef(
        long bookingId,
        String bookingCode,
        String status
) {
}
