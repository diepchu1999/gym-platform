package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingCancellationDetail;

import java.time.OffsetDateTime;

public record BookingCancellationResponse(
        String bookingCode,
        String status,
        String cancelledBy,
        String reason,
        OffsetDateTime cancelledAt,
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
    public static BookingCancellationResponse fromDomain(BookingCancellationDetail detail) {
        return new BookingCancellationResponse(
                detail.bookingCode(),
                detail.status().name(),
                detail.cancelledBy().name(),
                detail.reason(),
                detail.cancelledAt(),
                detail.restoration().restorationEligible(),
                detail.restoration().refundEligible(),
                detail.restoration().quotaRestorationEligible()
        );
    }
}
