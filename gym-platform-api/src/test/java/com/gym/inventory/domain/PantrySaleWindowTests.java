package com.gym.inventory.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PantrySaleWindowTests {
    private static final LocalDate DATE = LocalDate.of(2026, 8, 8);

    @Test
    void usesHalfOpenSixToTwentyTwoWindowInBusinessTimezone() {
        assertFalse(PantrySaleWindow.isOpen(at(LocalTime.of(5, 59, 59))));
        assertTrue(PantrySaleWindow.isOpen(at(LocalTime.of(6, 0))));
        assertTrue(PantrySaleWindow.isOpen(at(LocalTime.of(21, 59, 59))));
        assertFalse(PantrySaleWindow.isOpen(at(LocalTime.of(22, 0))));
    }

    private static java.time.Instant at(LocalTime time) {
        return LocalDateTime.of(DATE, time)
                .atZone(InventoryBusinessTime.BUSINESS_ZONE)
                .toInstant();
    }
}
