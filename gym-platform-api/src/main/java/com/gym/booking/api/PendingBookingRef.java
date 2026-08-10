package com.gym.booking.api;

import java.time.OffsetDateTime;

public record PendingBookingRef(
        long id,
        String code,
        String status,
        OffsetDateTime holdExpiresAt
) {
}
