package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingHoldPolicyTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-04T10:00:00+07:00");
    private static final Duration HOLD_DURATION = Duration.ofMinutes(15);
    private static final Duration MINIMUM_LEAD_TIME = Duration.ofMinutes(30);

    @Test
    void distantBookingUsesFullPaymentHoldDuration() {
        OffsetDateTime expiresAt = BookingHoldPolicy.calculateExpiry(
                NOW,
                NOW.plusHours(1),
                HOLD_DURATION,
                MINIMUM_LEAD_TIME
        );

        assertEquals(NOW.plusMinutes(15), expiresAt);
    }

    @Test
    void nearBookingCutsHoldOffAtStartTime() {
        OffsetDateTime startTime = NOW.plusMinutes(2);

        OffsetDateTime expiresAt = BookingHoldPolicy.calculateExpiry(
                NOW,
                startTime,
                HOLD_DURATION,
                Duration.ofMinutes(1)
        );

        assertEquals(startTime, expiresAt);
    }

    @Test
    void rejectsBookingInsideBusinessMinimumLeadTime() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> BookingHoldPolicy.calculateExpiry(
                        NOW,
                        NOW.plusMinutes(29).plusSeconds(59),
                        HOLD_DURATION,
                        MINIMUM_LEAD_TIME
                )
        );

        assertEquals(
                "startTime violates the minimum booking lead time of PT30M (BR-055)",
                exception.getMessage()
        );
    }
}
