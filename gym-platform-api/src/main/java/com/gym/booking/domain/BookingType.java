package com.gym.booking.domain;

public enum BookingType {
    PT,
    GROUP_CLASS,
    PRIVATE_ROOM,
    MASSAGE;

    public boolean supportsOpaqueResourceBooking() {
        return this == PRIVATE_ROOM || this == MASSAGE;
    }
}
