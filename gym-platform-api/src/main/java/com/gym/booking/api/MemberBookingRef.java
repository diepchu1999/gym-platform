package com.gym.booking.api;

import java.time.OffsetDateTime;

public record MemberBookingRef(
        long id,
        String code,
        String type,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        String paymentStatus
) {
}
