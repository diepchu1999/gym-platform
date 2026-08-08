package com.gym.massage.api;

import java.math.BigDecimal;

/** Trusted payment transitions for a paid massage booking. */
public interface MassagePaymentProvisioning {
    void claimPaymentOrder(long bookingId, long orderId);

    MassagePaidBookingRef activatePaidBooking(
            long bookingId,
            long orderId,
            BigDecimal paidAmount,
            String currency
    );
}
