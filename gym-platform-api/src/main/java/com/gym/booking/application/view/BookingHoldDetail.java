package com.gym.booking.application.view;

import com.gym.booking.domain.BookingHoldStatus;

import java.time.OffsetDateTime;

public record BookingHoldDetail(
        OffsetDateTime expiresAt,
        BookingHoldStatus status,
        OffsetDateTime createdAt
) {
}
