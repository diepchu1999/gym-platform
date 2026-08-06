package com.gym.booking.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

public record Booking(
        long id,
        String code,
        BookingType type,
        long memberId,
        long branchId,
        BookingPeriod period,
        BookingStatus status,
        BookingPaymentStatus paymentStatus,
        BookingQuotaType usedQuotaType,
        BigDecimal usedQuotaAmount,
        OffsetDateTime customerConfirmationDeadline,
        OffsetDateTime noShowAt,
        long version
) {
    public Booking {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(status, "status");
    }
}
