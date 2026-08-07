package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingActionRoutingPolicyTests {
    @Test
    void routesGroupClassActionsToTheOwningVertical() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> BookingActionRoutingPolicy.requireGenericActionSupported(
                        BookingType.GROUP_CLASS
                )
        );

        assertEquals(
                "GROUP_CLASS booking actions must use the group-class endpoints",
                exception.getMessage()
        );
    }

    @Test
    void permitsGenericActionsForResourceBookingVerticals() {
        EnumSet.complementOf(EnumSet.of(BookingType.GROUP_CLASS, BookingType.PT))
                .forEach(type -> assertDoesNotThrow(
                        () -> BookingActionRoutingPolicy.requireGenericActionSupported(type)
                ));
    }

    @Test
    void routesPtActionsToTheOwningVertical() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> BookingActionRoutingPolicy.requireGenericActionSupported(BookingType.PT)
        );

        assertEquals(
                "PT booking actions must use the PT endpoints",
                exception.getMessage()
        );
    }
}
