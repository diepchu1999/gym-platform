package com.gym.privateroom.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrivateRoomQuotaMonthTests {
    @Test
    void derivesMonthFromBookingStartInHoChiMinhCity() {
        OffsetDateTime utcStart = OffsetDateTime.parse("2026-07-31T18:30:00Z");

        assertEquals(
                LocalDate.of(2026, 8, 1),
                PrivateRoomQuotaMonth.fromBookingStart(utcStart)
        );
    }
}
