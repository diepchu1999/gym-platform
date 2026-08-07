package com.gym.privateroom.api;

import java.math.BigDecimal;

/** Trusted payment transition for a private-room booking owned by this module. */
public interface PrivateRoomPaymentProvisioning {
    void claimPaymentOrder(long bookingId, long orderId);

    PrivateRoomPaidBookingRef activatePaidBooking(
            long bookingId,
            long orderId,
            BigDecimal paidAmount,
            String currency
    );
}
