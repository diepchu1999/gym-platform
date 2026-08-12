package com.gym.privateroom.api;

public record PrivateRoomBookingEnrichmentRef(
        long bookingId,
        String roomCode,
        String roomName,
        int durationMinutes,
        int quotaMinutes,
        int paidMinutes
) {
}
