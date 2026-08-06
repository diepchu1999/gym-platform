package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingResourceDetail;

import java.time.OffsetDateTime;

public record BookingResourceResponse(
        String resourceType,
        long resourceId,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        OffsetDateTime releasedAt
) {
    static BookingResourceResponse fromDomain(BookingResourceDetail detail) {
        return new BookingResourceResponse(
                detail.resourceType().name(),
                detail.resourceId(),
                detail.startTime(),
                detail.endTime(),
                detail.releasedAt()
        );
    }
}
