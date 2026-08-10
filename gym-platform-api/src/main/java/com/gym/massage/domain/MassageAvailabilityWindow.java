package com.gym.massage.domain;

import com.gym.shared.error.DomainException;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Recurring local-time window interpreted in Asia/Ho_Chi_Minh. */
public record MassageAvailabilityWindow(
        int dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {
    public static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public MassageAvailabilityWindow {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw DomainException.validation("dayOfWeek must be between 0 and 6");
        }
        if (startTime == null || endTime == null) {
            throw DomainException.validation("availability startTime and endTime are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw DomainException.validation("availability endTime must be after startTime");
        }
    }

    public static MassageAvailabilityWindow from(
            Integer dayOfWeek,
            String startTime,
            String endTime
    ) {
        if (dayOfWeek == null) {
            throw DomainException.validation("dayOfWeek is required");
        }
        return new MassageAvailabilityWindow(
                dayOfWeek,
                parse(startTime, "startTime"),
                parse(endTime, "endTime")
        );
    }

    private static LocalTime parse(String value, String field) {
        if (value == null || value.isBlank()) {
            throw DomainException.validation(field + " is required");
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (DateTimeParseException exception) {
            throw DomainException.validation(
                    field + " is invalid (expected HH:mm or HH:mm:ss): " + value
            );
        }
    }
}
