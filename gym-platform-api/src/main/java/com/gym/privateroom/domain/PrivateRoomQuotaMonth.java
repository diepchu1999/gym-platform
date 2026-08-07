package com.gym.privateroom.domain;

import com.gym.shared.error.DomainException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class PrivateRoomQuotaMonth {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private PrivateRoomQuotaMonth() {
    }

    public static LocalDate fromBookingStart(OffsetDateTime startTime) {
        if (startTime == null) {
            throw DomainException.validation("startTime is required");
        }
        return startTime.atZoneSameInstant(BUSINESS_ZONE)
                .toLocalDate()
                .withDayOfMonth(1);
    }
}
