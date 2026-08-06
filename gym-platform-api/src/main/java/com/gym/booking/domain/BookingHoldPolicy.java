package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

import java.time.Duration;
import java.time.OffsetDateTime;

public final class BookingHoldPolicy {
    private BookingHoldPolicy() {
    }

    public static OffsetDateTime calculateExpiry(
            OffsetDateTime now,
            OffsetDateTime startTime,
            Duration holdDuration,
            Duration minimumLeadTime
    ) {
        requirePositive(holdDuration, "holdDuration");
        requireMinimumLeadTime(now, startTime, minimumLeadTime);

        OffsetDateTime fullHoldExpiry = now.plus(holdDuration);
        return fullHoldExpiry.isBefore(startTime) ? fullHoldExpiry : startTime;
    }

    public static void requireMinimumLeadTime(
            OffsetDateTime now,
            OffsetDateTime startTime,
            Duration minimumLeadTime
    ) {
        requirePositive(minimumLeadTime, "minimumLeadTime");
        OffsetDateTime minimumStart = now.plus(minimumLeadTime);
        if (startTime.isBefore(minimumStart)) {
            throw DomainException.validation(
                    "startTime violates the minimum booking lead time of "
                            + minimumLeadTime + " (BR-055)"
            );
        }
    }

    private static void requirePositive(Duration duration, String field) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(field + " must be positive");
        }
    }
}
