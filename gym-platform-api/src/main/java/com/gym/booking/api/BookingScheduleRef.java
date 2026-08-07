package com.gym.booking.api;

import java.time.OffsetDateTime;

public record BookingScheduleRef(
        long id,
        String code,
        String type,
        long memberId,
        long branchId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status
) {
}
