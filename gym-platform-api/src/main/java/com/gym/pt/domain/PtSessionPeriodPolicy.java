package com.gym.pt.domain;

import com.gym.shared.error.DomainException;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;

public final class PtSessionPeriodPolicy {
    public static final Duration SESSION_DURATION = Duration.ofMinutes(90);

    private PtSessionPeriodPolicy() {
    }

    public static OffsetDateTime requireAvailable(
            OffsetDateTime startTime,
            List<TrainerAvailabilityWindow> availability
    ) {
        if (startTime == null) {
            throw DomainException.validation("startTime is required");
        }
        OffsetDateTime endTime = startTime.plus(SESSION_DURATION);
        requireAvailablePeriod(startTime, endTime, availability);
        return endTime;
    }

    public static void requireAvailablePeriod(
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            List<TrainerAvailabilityWindow> availability
    ) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw DomainException.validation("PT session period is invalid");
        }
        ZonedDateTime localStart = startTime.atZoneSameInstant(
                TrainerAvailabilityWindow.BUSINESS_TIME_ZONE
        );
        ZonedDateTime localEnd = endTime.atZoneSameInstant(
                TrainerAvailabilityWindow.BUSINESS_TIME_ZONE
        );
        if (!localStart.toLocalDate().equals(localEnd.toLocalDate())
                || localStart.toLocalTime().isBefore(
                        TrainerAvailabilityWindow.SERVICE_OPENS_AT
                )
                || localEnd.toLocalTime().isAfter(
                        TrainerAvailabilityWindow.SERVICE_CLOSES_AT
                )) {
            throw DomainException.validation(
                    "A 90-minute PT session must stay within 06:00-22:00 Asia/Ho_Chi_Minh"
            );
        }
        int dayOfWeek = localStart.getDayOfWeek().getValue() % 7;
        boolean covered = availability != null && availability.stream().anyMatch(window ->
                window.dayOfWeek() == dayOfWeek
                        && !localStart.toLocalTime().isBefore(window.startTime())
                        && !localEnd.toLocalTime().isAfter(window.endTime())
        );
        if (!covered) {
            throw DomainException.validation(
                    "PT session must fit completely within one trainer availability window"
            );
        }
    }
}
