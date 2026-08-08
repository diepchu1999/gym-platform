package com.gym.booking.api;

import java.time.OffsetDateTime;

/** Narrow payment-facing view of a booking and its hold. */
public record BookingPaymentRef(
        long id,
        String code,
        String type,
        long memberId,
        long branchId,
        String status,
        String paymentStatus,
        OffsetDateTime holdExpiresAt,
        String holdStatus
) {
}
