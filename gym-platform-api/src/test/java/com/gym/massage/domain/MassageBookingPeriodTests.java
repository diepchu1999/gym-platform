package com.gym.massage.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MassageBookingPeriodTests {
    @Test
    void usesTheInternalServiceDuration() {
        MassageBookingPeriod period = MassageBookingPeriod.forService(
                OffsetDateTime.parse("2026-08-10T09:00:00+07:00"),
                75
        );

        assertEquals(
                OffsetDateTime.parse("2026-08-10T10:15:00+07:00"),
                period.endTime()
        );
    }

    @Test
    void requiresTheWholeBookingToFitOneAvailabilityWindow() {
        MassageBookingPeriod period = MassageBookingPeriod.forService(
                OffsetDateTime.parse("2026-08-10T09:00:00+07:00"),
                90
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> period.requireCoveredBy(List.of(new MassageAvailabilityWindow(
                        1,
                        LocalTime.of(9, 30),
                        LocalTime.of(17, 0)
                )))
        );

        assertEquals(
                "Massage booking must fit completely within one staff availability window",
                exception.getMessage()
        );
    }
}
