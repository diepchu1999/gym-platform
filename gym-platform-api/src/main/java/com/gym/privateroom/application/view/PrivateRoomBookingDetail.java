package com.gym.privateroom.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PrivateRoomBookingDetail(
        String bookingCode,
        String memberCode,
        String privateRoomCode,
        String branchCode,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        String status,
        int durationMinutes,
        int quotaMinutes,
        int paidMinutes,
        BigDecimal paidAmount,
        BigDecimal hourlyPriceSnapshot,
        String currency,
        OffsetDateTime paymentHoldExpiresAt,
        String quotaReservationStatus
) {
}
