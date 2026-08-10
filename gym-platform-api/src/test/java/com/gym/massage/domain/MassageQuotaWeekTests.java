package com.gym.massage.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MassageQuotaWeekTests {
    @Test
    void mondayStartsANewWeekInHoChiMinhCity() {
        assertEquals(
                LocalDate.of(2026, 8, 10),
                MassageQuotaWeek.fromBookingStart(
                        OffsetDateTime.parse("2026-08-10T00:00:00+07:00")
                )
        );
    }

    @Test
    void sundayBelongsToThePreviousMonday() {
        assertEquals(
                LocalDate.of(2026, 8, 3),
                MassageQuotaWeek.fromBookingStart(
                        OffsetDateTime.parse("2026-08-09T23:59:59+07:00")
                )
        );
    }

    @Test
    void convertsTheInstantBeforeCalculatingTheWeek() {
        assertEquals(
                LocalDate.of(2026, 8, 10),
                MassageQuotaWeek.fromBookingStart(
                        OffsetDateTime.parse("2026-08-09T18:00:00Z")
                )
        );
    }
}
