package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingLifecyclePolicyTests {
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-08-05T10:00:00+07:00");

    @Test
    void checkInAcceptsConfirmedAndOptionalWaitingStates() {
        assertDoesNotThrow(() -> BookingLifecyclePolicy.requireCanCheckIn(
                booking(BookingStatus.CONFIRMED),
                START.minusMinutes(5)
        ));
        assertDoesNotThrow(() -> BookingLifecyclePolicy.requireCanCheckIn(
                booking(BookingStatus.WAITING_CUSTOMER_CONFIRMATION),
                START.plusMinutes(29)
        ));
    }

    @Test
    void checkInRejectsAtNoShowDeadline() {
        assertThrows(
                DomainException.class,
                () -> BookingLifecyclePolicy.requireCanCheckIn(
                        booking(BookingStatus.CONFIRMED),
                        START.plusMinutes(30)
                )
        );
    }

    @Test
    void startAndCompleteRequireTheirExactPredecessors() {
        assertDoesNotThrow(() -> BookingLifecyclePolicy.requireCanStart(
                booking(BookingStatus.CHECKED_IN)
        ));
        assertThrows(
                DomainException.class,
                () -> BookingLifecyclePolicy.requireCanStart(booking(BookingStatus.CONFIRMED))
        );
        assertDoesNotThrow(() -> BookingLifecyclePolicy.requireCanComplete(
                booking(BookingStatus.IN_PROGRESS)
        ));
        assertThrows(
                DomainException.class,
                () -> BookingLifecyclePolicy.requireCanComplete(
                        booking(BookingStatus.CHECKED_IN)
                )
        );
    }

    @Test
    void abortedBookingCannotReenterTheServiceLifecycle() {
        Booking aborted = booking(BookingStatus.ABORTED);

        assertThrows(
                DomainException.class,
                () -> BookingLifecyclePolicy.requireCanCheckIn(aborted, START)
        );
        assertThrows(DomainException.class, () -> BookingLifecyclePolicy.requireCanStart(aborted));
        assertThrows(
                DomainException.class,
                () -> BookingLifecyclePolicy.requireCanComplete(aborted)
        );
    }

    private static Booking booking(BookingStatus status) {
        return new Booking(
                1L,
                "BKG-000001",
                BookingType.PT,
                2L,
                3L,
                BookingPeriod.of(START, START.plusMinutes(90)),
                status,
                null,
                null,
                null,
                null,
                null,
                0L
        );
    }
}
