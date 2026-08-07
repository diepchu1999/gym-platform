package com.gym.booking.api;

/**
 * Trusted internal booking transitions. Vertical modules consume quota before
 * creating a confirmed booking; payment confirms only after a valid SESSION
 * order item is paid.
 *
 * <p>TODO(P6/payment integration): link the booking through
 * {@code order_item(item_type='SESSION', ref_id=booking.id)} before invoking
 * {@link #confirmAfterPayment(long)}.</p>
 */
public interface BookingProvisioning {
    BookingRef createConfirmedWithEntitlement(ConfirmedBookingRequest request);

    PendingBookingRef createPendingPayment(PendingPaymentBookingRequest request);

    BookingRef confirmAfterPayment(long bookingId);
}
