package com.gym.massage.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

public record MassageBookingPeriod(OffsetDateTime startTime, OffsetDateTime endTime) {
    public static MassageBookingPeriod forService(
            OffsetDateTime startTime,
            int durationMinutes
    ) {
        if (startTime == null) {
            throw DomainException.validation("startTime is required");
        }
        if (durationMinutes <= 0) {
            throw DomainException.validation("Massage service duration must be > 0");
        }
        OffsetDateTime endTime = startTime.plusMinutes(durationMinutes);
        ZonedDateTime localStart = startTime.atZoneSameInstant(
                MassageAvailabilityWindow.BUSINESS_TIME_ZONE
        );
        ZonedDateTime localEnd = endTime.atZoneSameInstant(
                MassageAvailabilityWindow.BUSINESS_TIME_ZONE
        );
        if (!localStart.toLocalDate().equals(localEnd.toLocalDate())) {
            throw DomainException.validation(
                    "Massage booking must stay within one Asia/Ho_Chi_Minh calendar day"
            );
        }
        return new MassageBookingPeriod(startTime, endTime);
    }

    public void requireCoveredBy(java.util.List<MassageAvailabilityWindow> availability) {
        ZonedDateTime localStart = startTime.atZoneSameInstant(
                MassageAvailabilityWindow.BUSINESS_TIME_ZONE
        );
        ZonedDateTime localEnd = endTime.atZoneSameInstant(
                MassageAvailabilityWindow.BUSINESS_TIME_ZONE
        );
        int dayOfWeek = localStart.getDayOfWeek().getValue() % 7;
        boolean covered = availability != null && availability.stream().anyMatch(window ->
                window.dayOfWeek() == dayOfWeek
                        && !localStart.toLocalTime().isBefore(window.startTime())
                        && !localEnd.toLocalTime().isAfter(window.endTime())
        );
        if (!covered) {
            throw DomainException.validation(
                    "Massage booking must fit completely within one staff availability window"
            );
        }
    }
}
