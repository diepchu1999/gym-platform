package com.gym.pt.domain;

import com.gym.shared.error.DomainException;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/**
 * A recurring weekly availability window. Database TIME values are interpreted
 * in {@link #BUSINESS_TIME_ZONE}; they never represent UTC instants by themselves.
 */
public record TrainerAvailabilityWindow(
        int dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {
    public static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final LocalTime SERVICE_OPENS_AT = LocalTime.of(6, 0);
    public static final LocalTime SERVICE_CLOSES_AT = LocalTime.of(22, 0);

    public TrainerAvailabilityWindow {
        if (dayOfWeek < 0 || dayOfWeek > 6) {
            throw DomainException.validation("dayOfWeek must be between 0 and 6");
        }
        if (startTime == null || endTime == null) {
            throw DomainException.validation("availability startTime and endTime are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw DomainException.validation("availability endTime must be after startTime");
        }
        if (startTime.isBefore(SERVICE_OPENS_AT) || endTime.isAfter(SERVICE_CLOSES_AT)) {
            throw DomainException.validation(
                    "PT availability must stay within 06:00-22:00 Asia/Ho_Chi_Minh"
            );
        }
    }

    public static TrainerAvailabilityWindow from(
            Integer dayOfWeek,
            String startTime,
            String endTime
    ) {
        if (dayOfWeek == null) {
            throw DomainException.validation("dayOfWeek is required");
        }
        return new TrainerAvailabilityWindow(
                dayOfWeek,
                parseTime(startTime, "startTime"),
                parseTime(endTime, "endTime")
        );
    }

    private static LocalTime parseTime(String value, String field) {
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
