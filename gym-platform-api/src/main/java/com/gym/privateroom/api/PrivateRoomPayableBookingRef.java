package com.gym.privateroom.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PrivateRoomPayableBookingRef(
        long bookingId,
        String bookingCode,
        long memberId,
        long branchId,
        String status,
        BigDecimal paidAmount,
        String currency,
        OffsetDateTime paymentHoldExpiresAt,
        Long paymentOrderId
) {
}
