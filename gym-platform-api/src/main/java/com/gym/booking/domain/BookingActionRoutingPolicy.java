package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

public final class BookingActionRoutingPolicy {
    private BookingActionRoutingPolicy() {
    }

    public static void requireGenericActionSupported(BookingType bookingType) {
        if (bookingType == BookingType.GROUP_CLASS) {
            throw DomainException.validation(
                    "GROUP_CLASS booking actions must use the group-class endpoints"
            );
        }
    }
}
