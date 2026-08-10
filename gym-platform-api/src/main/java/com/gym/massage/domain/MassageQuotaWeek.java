package com.gym.massage.domain;

import com.gym.shared.error.DomainException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public final class MassageQuotaWeek {
    public static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private MassageQuotaWeek() {
    }

    public static LocalDate fromBookingStart(OffsetDateTime bookingStart) {
        if (bookingStart == null) {
            throw DomainException.validation("booking startTime is required");
        }
        return bookingStart.atZoneSameInstant(BUSINESS_TIME_ZONE)
                .toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
