package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingNoShowPolicyTests {
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-08-05T10:00:00+07:00");

    @Test
    void deadlineIsAlwaysThirtyMinutesAfterBookingStart() {
        assertEquals(START.plusMinutes(30), BookingNoShowPolicy.deadline(booking(
                BookingStatus.CONFIRMED
        )));
    }

    @Test
    void confirmedBookingCanMoveDirectlyToNoShowAtDeadline() {
        assertDoesNotThrow(() -> BookingNoShowPolicy.requireCanMarkNoShow(
                booking(BookingStatus.CONFIRMED),
                START.plusMinutes(30)
        ));
    }

    @Test
    void waitingIsOptionalAndOnlyValidDuringLateArrivalWindow() {
        assertDoesNotThrow(() -> BookingNoShowPolicy.requireCanWaitForCustomer(
                booking(BookingStatus.CONFIRMED),
                START.plusMinutes(1)
        ));
        assertThrows(
                DomainException.class,
                () -> BookingNoShowPolicy.requireCanWaitForCustomer(
                        booking(BookingStatus.CONFIRMED),
                        START.plusMinutes(30)
                )
        );
    }

    private static Booking booking(BookingStatus status) {
        return new Booking(
                1L,
                "BKG-000001",
                BookingType.PRIVATE_ROOM,
                2L,
                3L,
                BookingPeriod.of(START, START.plusHours(1)),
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
