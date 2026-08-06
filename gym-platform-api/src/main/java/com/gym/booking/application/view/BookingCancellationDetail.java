package com.gym.booking.application.view;

import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.RestorationEligibility;

import java.time.OffsetDateTime;

public record BookingCancellationDetail(
        String bookingCode,
        BookingStatus status,
        BookingCancellationOrigin cancelledBy,
        String reason,
        OffsetDateTime cancelledAt,
        RestorationEligibility restoration
) {
}
