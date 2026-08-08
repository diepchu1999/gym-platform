package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

public final class BookingActionRoutingPolicy {
    private BookingActionRoutingPolicy() {
    }

    public static void requireGenericActionSupported(BookingType bookingType) {
        if (bookingType == BookingType.GROUP_CLASS
                || bookingType == BookingType.PT
                || bookingType == BookingType.PRIVATE_ROOM
                || bookingType == BookingType.MASSAGE) {
            throw DomainException.validation(
                    bookingType + " booking actions must use the "
                            + owningEndpoint(bookingType)
                            + " endpoints"
            );
        }
    }

    private static String owningEndpoint(BookingType bookingType) {
        return switch (bookingType) {
            case GROUP_CLASS -> "group-class";
            case PT -> "PT";
            case PRIVATE_ROOM -> "private-room";
            case MASSAGE -> "massage";
            default -> throw new IllegalArgumentException(
                    "No owning endpoint for generic booking type: " + bookingType
            );
        };
    }
}
