package com.gym.privateroom.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PrivateRoomBookingPeriodTests {
    private static final OffsetDateTime START = OffsetDateTime.parse(
            "2026-08-10T10:00:00+07:00"
    );

    @Test
    void acceptsAtMostOneHundredTwentyWholeMinutes() {
        PrivateRoomBookingPeriod period = PrivateRoomBookingPeriod.of(
                START,
                START.plusMinutes(120)
        );

        assertEquals(120, period.durationMinutes());
    }

    @Test
    void rejectsDurationLongerThanTwoHours() {
        assertThrows(
                DomainException.class,
                () -> PrivateRoomBookingPeriod.of(START, START.plusMinutes(121))
        );
    }

    @Test
    void rejectsTimesNotAlignedToWholeMinutes() {
        assertThrows(
                DomainException.class,
                () -> PrivateRoomBookingPeriod.of(START, START.plusSeconds(61))
        );
    }
}
