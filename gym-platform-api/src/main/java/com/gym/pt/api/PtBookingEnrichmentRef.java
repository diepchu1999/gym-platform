package com.gym.pt.api;

public record PtBookingEnrichmentRef(
        long bookingId,
        String trainerCode,
        String trainerTierCode,
        String trainerTierName
) {
}
