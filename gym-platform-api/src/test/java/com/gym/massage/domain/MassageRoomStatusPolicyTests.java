package com.gym.massage.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MassageRoomStatusPolicyTests {
    @Test
    void permitsCleaningCompletionOnlyFromCleaning() {
        assertDoesNotThrow(() -> MassageRoomStatusPolicy.requireCanCompleteCleaning(
                MassageRoomStatus.CLEANING
        ));
        assertThrows(
                DomainException.class,
                () -> MassageRoomStatusPolicy.requireCanCompleteCleaning(
                        MassageRoomStatus.AVAILABLE
                )
        );
    }

    @Test
    void closedRoomCanOnlyBeReopened() {
        assertDoesNotThrow(() -> MassageRoomStatusPolicy.requireCanReopen(
                MassageRoomStatus.CLOSED
        ));
        assertThrows(
                DomainException.class,
                () -> MassageRoomStatusPolicy.requireCanEnterMaintenance(
                        MassageRoomStatus.CLOSED
                )
        );
    }
}
