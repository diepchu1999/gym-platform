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
                    bookingType + " booking actions must use "
                            + owningEndpoint(bookingType)
            );
        }
    }

    private static String owningEndpoint(BookingType bookingType) {
        return switch (bookingType) {
            case GROUP_CLASS -> "the /api/v1/admin/group-classes endpoints";
            case PT -> "the /api/v1/admin/pt/bookings endpoints";
            case PRIVATE_ROOM -> "the /api/v1/admin/private-rooms/bookings endpoints";
            case MASSAGE -> "the /api/v1/admin/massage/bookings endpoints";
            default -> throw new IllegalArgumentException(
                    "No owning endpoint for generic booking type: " + bookingType
            );
        };
    }
}
