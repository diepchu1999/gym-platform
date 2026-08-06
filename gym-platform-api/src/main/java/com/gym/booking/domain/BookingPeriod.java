package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;

public record BookingPeriod(OffsetDateTime startTime, OffsetDateTime endTime) {
    public static BookingPeriod of(OffsetDateTime startTime, OffsetDateTime endTime) {
        if (startTime == null) {
            throw DomainException.validation("startTime is required");
        }
        if (endTime == null) {
            throw DomainException.validation("endTime is required");
        }
        if (!endTime.isAfter(startTime)) {
            throw DomainException.validation("endTime must be after startTime");
        }
        return new BookingPeriod(startTime, endTime);
    }

    public void requireFutureStart(OffsetDateTime now) {
        if (!startTime.isAfter(now)) {
            throw DomainException.validation("startTime must be in the future");
        }
    }
}
