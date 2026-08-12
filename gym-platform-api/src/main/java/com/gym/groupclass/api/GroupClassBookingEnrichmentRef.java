package com.gym.groupclass.api;

public record GroupClassBookingEnrichmentRef(
        long bookingId,
        String sessionCode,
        String classTypeCode,
        String classTypeName
) {
}
