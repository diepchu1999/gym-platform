package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingPeriodTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-04T10:00:00+07:00");

    @Test
    void acceptsFuturePeriodWithExclusiveEnd() {
        BookingPeriod period = BookingPeriod.of(NOW.plusHours(1), NOW.plusHours(2));

        assertDoesNotThrow(() -> period.requireFutureStart(NOW));
    }

    @Test
    void rejectsPeriodWhoseEndIsNotAfterStart() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> BookingPeriod.of(NOW.plusHours(1), NOW.plusHours(1))
        );

        assertEquals("endTime must be after startTime", exception.getMessage());
    }

    @Test
    void rejectsStartAtCurrentInstant() {
        BookingPeriod period = BookingPeriod.of(NOW, NOW.plusHours(1));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> period.requireFutureStart(NOW)
        );

        assertEquals("startTime must be in the future", exception.getMessage());
    }
}
