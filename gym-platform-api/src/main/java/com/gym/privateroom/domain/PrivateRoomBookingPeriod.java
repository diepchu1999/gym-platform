package com.gym.privateroom.domain;

import com.gym.shared.error.DomainException;

import java.time.Duration;
import java.time.OffsetDateTime;

public record PrivateRoomBookingPeriod(
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        int durationMinutes
) {
    public static final int MAX_DURATION_MINUTES = 120;

    public static PrivateRoomBookingPeriod of(
            OffsetDateTime startTime,
            OffsetDateTime endTime
    ) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw DomainException.validation("endTime must be after startTime");
        }
        long durationSeconds = Duration.between(startTime, endTime).toSeconds();
        if (durationSeconds % 60 != 0) {
            throw DomainException.validation(
                    "Private-room booking times must align to whole minutes"
            );
        }
        long minutes = durationSeconds / 60;
        if (minutes <= 0 || minutes > MAX_DURATION_MINUTES) {
            throw DomainException.validation(
                    "Private-room booking duration must be between 1 and 120 minutes"
            );
        }
        return new PrivateRoomBookingPeriod(
                startTime,
                endTime,
                Math.toIntExact(minutes)
        );
    }
}
