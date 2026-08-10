package com.gym.privateroom.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrivateRoomStatusPolicyTests {
    @Test
    void onlyMaintenanceAndClosedBlockFutureBookings() {
        assertTrue(PrivateRoomStatusPolicy.blocksFutureBooking(
                PrivateRoomStatus.MAINTENANCE
        ));
        assertTrue(PrivateRoomStatusPolicy.blocksFutureBooking(PrivateRoomStatus.CLOSED));
        assertFalse(PrivateRoomStatusPolicy.blocksFutureBooking(PrivateRoomStatus.AVAILABLE));
        assertFalse(PrivateRoomStatusPolicy.blocksFutureBooking(PrivateRoomStatus.BOOKED));
        assertFalse(PrivateRoomStatusPolicy.blocksFutureBooking(PrivateRoomStatus.IN_USE));
        assertFalse(PrivateRoomStatusPolicy.blocksFutureBooking(PrivateRoomStatus.CLEANING));
    }

    @Test
    void cleaningCompletionRequiresCleaningStatus() {
        assertDoesNotThrow(() -> PrivateRoomStatusPolicy.requireCanCompleteCleaning(
                PrivateRoomStatus.CLEANING
        ));
        assertThrows(
                DomainException.class,
                () -> PrivateRoomStatusPolicy.requireCanCompleteCleaning(
                        PrivateRoomStatus.AVAILABLE
                )
        );
    }

    @Test
    void occupiedRoomCannotBeClosedOrSentToMaintenance() {
        assertThrows(
                DomainException.class,
                () -> PrivateRoomStatusPolicy.requireCanClose(PrivateRoomStatus.IN_USE)
        );
        assertThrows(
                DomainException.class,
                () -> PrivateRoomStatusPolicy.requireCanEnterMaintenance(
                        PrivateRoomStatus.IN_USE
                )
        );
    }

    @Test
    void onlyMaintenanceOrClosedRoomCanBeReopened() {
        assertDoesNotThrow(() -> PrivateRoomStatusPolicy.requireCanReopen(
                PrivateRoomStatus.MAINTENANCE
        ));
        assertDoesNotThrow(() -> PrivateRoomStatusPolicy.requireCanReopen(
                PrivateRoomStatus.CLOSED
        ));
        assertThrows(
                DomainException.class,
                () -> PrivateRoomStatusPolicy.requireCanReopen(PrivateRoomStatus.CLEANING)
        );
    }
}
