package com.gym.booking.application.view;

import com.gym.booking.domain.BookingResourceType;

import java.time.OffsetDateTime;

public record BookingResourceDetail(
        BookingResourceType resourceType,
        long resourceId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        OffsetDateTime releasedAt
) {
}
