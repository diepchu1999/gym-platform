package com.gym.massage.api;

public record MassageBookingEnrichmentRef(
        long bookingId,
        String serviceCode,
        String serviceName,
        String roomCode,
        String roomName,
        int durationMinutes,
        boolean freeQuotaUsed
) {
}
