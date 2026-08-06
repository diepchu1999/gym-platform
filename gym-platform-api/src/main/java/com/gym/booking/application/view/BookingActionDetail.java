package com.gym.booking.application.view;

import com.gym.booking.domain.BookingStatus;

import java.time.OffsetDateTime;

public record BookingActionDetail(
        String bookingCode,
        BookingStatus status,
        OffsetDateTime actionAt,
        OffsetDateTime customerConfirmationDeadline
) {
}
