package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingResourceReassignmentDetail;

import java.time.OffsetDateTime;

public record BookingResourceReassignmentResponse(
        String interruptionCode,
        String bookingCode,
        String status,
        String reason,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible,
        ResourceResponse previousResource,
        ResourceResponse replacementResource,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        OffsetDateTime occurredAt
) {
    public static BookingResourceReassignmentResponse fromDomain(
            BookingResourceReassignmentDetail detail
    ) {
        return new BookingResourceReassignmentResponse(
                detail.interruptionCode(),
                detail.bookingCode(),
                detail.status().name(),
                detail.reason().name(),
                detail.resolution().name(),
                detail.approvalStatus().name(),
                detail.restoration().restorationEligible(),
                detail.restoration().refundEligible(),
                detail.restoration().quotaRestorationEligible(),
                new ResourceResponse(
                        detail.previousResource().type().name(),
                        detail.previousResource().id()
                ),
                new ResourceResponse(
                        detail.replacementResource().type().name(),
                        detail.replacementResource().id()
                ),
                detail.remainingPeriod().startTime(),
                detail.remainingPeriod().endTime(),
                detail.occurredAt()
        );
    }

    public record ResourceResponse(String resourceType, long resourceId) {
    }
}
