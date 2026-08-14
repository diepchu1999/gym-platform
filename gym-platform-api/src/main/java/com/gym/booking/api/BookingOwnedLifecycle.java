package com.gym.booking.api;

/**
 * Trusted lifecycle operations for the module that owns a booking vertical.
 * The owning module performs its entitlement bookkeeping in the same transaction.
 */
public interface BookingOwnedLifecycle {
    BookingRef checkIn(BookingOwnedActionRequest request);

    BookingRef markNoShow(BookingOwnedActionRequest request);

    BookingRef start(BookingOwnedActionRequest request);

    BookingRef complete(BookingOwnedActionRequest request);

    int completeCheckedInBatch(BookingOwnedBatchCompletionRequest request);

    BookingCancellationRef cancel(BookingOwnedCancellationRequest request);
}
