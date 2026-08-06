package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingInterruptionDetail;

import java.time.OffsetDateTime;

public record BookingInterruptionResponse(
        String interruptionCode,
        String bookingCode,
        String status,
        String reason,
        String resolution,
        String approvalStatus,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible,
        OffsetDateTime occurredAt
) {
    public static BookingInterruptionResponse fromDomain(BookingInterruptionDetail detail) {
        return new BookingInterruptionResponse(
                detail.interruptionCode(),
                detail.bookingCode(),
                detail.status().name(),
                detail.reason().name(),
                detail.resolution().name(),
                detail.approvalStatus().name(),
                detail.restoration().restorationEligible(),
                detail.restoration().refundEligible(),
                detail.restoration().quotaRestorationEligible(),
                detail.occurredAt()
        );
    }
}
