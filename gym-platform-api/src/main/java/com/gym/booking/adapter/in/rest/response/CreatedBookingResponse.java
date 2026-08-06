package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.CreatedBookingDetail;

import java.time.OffsetDateTime;
import java.util.List;

public record CreatedBookingResponse(
        String bookingCode,
        String bookingType,
        String memberCode,
        String branchCode,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        String paymentStatus,
        List<ResourceResponse> resources,
        OffsetDateTime holdExpiresAt,
        OffsetDateTime createdAt
) {
    public static CreatedBookingResponse fromDomain(CreatedBookingDetail detail) {
        return new CreatedBookingResponse(
                detail.bookingCode(),
                detail.bookingType().name(),
                detail.memberCode(),
                detail.branchCode(),
                detail.startTime(),
                detail.endTime(),
                detail.status().name(),
                detail.paymentStatus().name(),
                detail.resources().stream()
                        .map(resource -> new ResourceResponse(resource.type().name(), resource.id()))
                        .toList(),
                detail.holdExpiresAt(),
                detail.createdAt()
        );
    }

    public record ResourceResponse(String resourceType, long resourceId) {
    }
}
