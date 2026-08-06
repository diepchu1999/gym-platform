package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

import java.time.Duration;
import java.time.OffsetDateTime;

public final class BookingNoShowPolicy {
    public static final Duration LATE_ARRIVAL_LIMIT = Duration.ofMinutes(30);

    private BookingNoShowPolicy() {
    }

    public static OffsetDateTime deadline(Booking booking) {
        return booking.period().startTime().plus(LATE_ARRIVAL_LIMIT);
    }

    public static void requireCanWaitForCustomer(Booking booking, OffsetDateTime now) {
        if (booking.status() != BookingStatus.CONFIRMED) {
            throw invalidTransition(booking, BookingStatus.WAITING_CUSTOMER_CONFIRMATION);
        }
        OffsetDateTime deadline = deadline(booking);
        if (now.isBefore(booking.period().startTime()) || !now.isBefore(deadline)) {
            throw DomainException.conflict(
                    "Booking can wait for customer only after startTime and before the no-show deadline"
            );
        }
    }

    public static void requireCanMarkNoShow(Booking booking, OffsetDateTime now) {
        if (booking.status() != BookingStatus.CONFIRMED
                && booking.status() != BookingStatus.WAITING_CUSTOMER_CONFIRMATION) {
            throw invalidTransition(booking, BookingStatus.NO_SHOW);
        }
        if (now.isBefore(deadline(booking))) {
            throw DomainException.conflict("Booking has not reached its no-show deadline");
        }
    }

    private static DomainException invalidTransition(Booking booking, BookingStatus target) {
        return DomainException.conflict(
                "Booking cannot move from " + booking.status() + " to " + target
        );
    }
}
