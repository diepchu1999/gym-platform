package com.gym.massage.api;

import java.util.Optional;

public interface MassagePaymentDirectory {
    Optional<MassagePayableBookingRef> findPayableByBookingCode(String bookingCode);

    Optional<MassagePayableBookingRef> findPayableByBookingId(long bookingId);
}
