package com.gym.booking.api;

import java.util.List;

public record GroupBookingInterruptionRequest(
        List<Long> bookingIds,
        String expectedBookingType,
        String sourceGroupIncidentCode,
        String reason,
        long staffActorId
) {
}
