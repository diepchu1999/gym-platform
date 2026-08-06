package com.gym.booking.application.query;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingCalendarQueryTests {
    @Test
    void requiresAForwardCalendarWindow() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> BookingCalendarQuery.from(
                        "HCM-Q1", null, null, null,
                        "2026-08-06T08:00:00+07:00",
                        "2026-08-06T08:00:00+07:00",
                        null, null, "subject"
                )
        );

        assertEquals("toTime must be after fromTime", exception.getMessage());
    }
}
