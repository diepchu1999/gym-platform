package com.gym.booking.adapter.in.rest.response;

import com.gym.booking.application.view.BookingActionDetail;

import java.time.OffsetDateTime;

public record BookingActionResponse(
        String bookingCode,
        String status,
        OffsetDateTime actionAt,
        OffsetDateTime customerConfirmationDeadline
) {
    public static BookingActionResponse fromDomain(BookingActionDetail detail) {
        return new BookingActionResponse(
                detail.bookingCode(),
                detail.status().name(),
                detail.actionAt(),
                detail.customerConfirmationDeadline()
        );
    }
}
