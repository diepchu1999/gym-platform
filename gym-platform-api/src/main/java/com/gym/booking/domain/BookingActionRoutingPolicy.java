package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

public final class BookingActionRoutingPolicy {
    private BookingActionRoutingPolicy() {
    }

    public static void requireGenericActionSupported(BookingType bookingType) {
        if (bookingType == BookingType.GROUP_CLASS || bookingType == BookingType.PT) {
            throw DomainException.validation(
                    bookingType + " booking actions must use the "
                            + (bookingType == BookingType.PT ? "PT" : "group-class")
                            + " endpoints"
            );
        }
    }
}
