package com.gym.privateroom.api;

import java.util.Optional;

public interface PrivateRoomPaymentDirectory {
    Optional<PrivateRoomPayableBookingRef> findPayableByBookingCode(String bookingCode);

    Optional<PrivateRoomPayableBookingRef> findPayableByBookingId(long bookingId);
}
