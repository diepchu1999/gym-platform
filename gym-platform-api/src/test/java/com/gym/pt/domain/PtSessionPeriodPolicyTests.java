package com.gym.pt.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PtSessionPeriodPolicyTests {
    private static final List<TrainerAvailabilityWindow> MONDAY_FULL_DAY = List.of(
            TrainerAvailabilityWindow.from(1, "06:00", "22:00")
    );

    @Test
    void derivesFixedNinetyMinuteSession() {
        OffsetDateTime start = localTime("2026-08-10T06:00:00+07:00");

        OffsetDateTime end = PtSessionPeriodPolicy.requireAvailable(
                start,
                MONDAY_FULL_DAY
        );

        assertEquals(start.plusMinutes(90), end);
    }

    @Test
    void acceptsSessionEndingExactlyAtServiceClose() {
        assertDoesNotThrow(() -> PtSessionPeriodPolicy.requireAvailable(
                localTime("2026-08-10T20:30:00+07:00"),
                MONDAY_FULL_DAY
        ));
    }

    @Test
    void rejectsSessionThatRunsPastServiceClose() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> PtSessionPeriodPolicy.requireAvailable(
                        localTime("2026-08-10T21:00:00+07:00"),
                        MONDAY_FULL_DAY
                )
        );

        assertEquals(
                "A 90-minute PT session must stay within 06:00-22:00 Asia/Ho_Chi_Minh",
                exception.getMessage()
        );
    }

    @Test
    void requiresOneAvailabilityWindowToCoverTheWholeSession() {
        List<TrainerAvailabilityWindow> adjacentWindows = List.of(
                TrainerAvailabilityWindow.from(1, "09:00", "10:00"),
                TrainerAvailabilityWindow.from(1, "10:00", "12:00")
        );

        assertThrows(
                DomainException.class,
                () -> PtSessionPeriodPolicy.requireAvailable(
                        localTime("2026-08-10T09:30:00+07:00"),
                        adjacentWindows
                )
        );
    }

    @Test
    void interpretsOffsetInputInHoChiMinhTime() {
        OffsetDateTime utcStart = OffsetDateTime.of(
                2026,
                8,
                9,
                23,
                0,
                0,
                0,
                ZoneOffset.UTC
        );

        assertDoesNotThrow(() -> PtSessionPeriodPolicy.requireAvailable(
                utcStart,
                MONDAY_FULL_DAY
        ));
    }

    private static OffsetDateTime localTime(String value) {
        return OffsetDateTime.parse(value);
    }
}
