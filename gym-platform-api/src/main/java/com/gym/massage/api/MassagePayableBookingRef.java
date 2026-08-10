package com.gym.massage.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MassagePayableBookingRef(
        long bookingId,
        String bookingCode,
        long memberId,
        long branchId,
        String status,
        String paymentStatus,
        BigDecimal paidAmount,
        String currency,
        OffsetDateTime paymentHoldExpiresAt,
        String paymentHoldStatus,
        Long paymentOrderId,
        String serviceCode,
        String serviceName
) {
}
