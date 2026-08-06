package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;

public final class BookingLifecyclePolicy {
    private BookingLifecyclePolicy() {
    }

    public static void requireCanCheckIn(Booking booking, OffsetDateTime now) {
        if (booking.status() != BookingStatus.CONFIRMED
                && booking.status() != BookingStatus.WAITING_CUSTOMER_CONFIRMATION) {
            throw invalidTransition(booking, BookingStatus.CHECKED_IN);
        }
        if (!now.isBefore(BookingNoShowPolicy.deadline(booking))) {
            throw DomainException.conflict("Booking has reached its no-show deadline");
        }
    }

    public static void requireCanStart(Booking booking) {
        requireStatus(booking, BookingStatus.CHECKED_IN, BookingStatus.IN_PROGRESS);
    }

    public static void requireCanComplete(Booking booking) {
        requireStatus(booking, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED);
    }

    private static void requireStatus(
            Booking booking,
            BookingStatus expected,
            BookingStatus target
    ) {
        if (booking.status() != expected) {
            throw invalidTransition(booking, target);
        }
    }

    private static DomainException invalidTransition(Booking booking, BookingStatus target) {
        return DomainException.conflict(
                "Booking cannot move from " + booking.status() + " to " + target
        );
    }
}
