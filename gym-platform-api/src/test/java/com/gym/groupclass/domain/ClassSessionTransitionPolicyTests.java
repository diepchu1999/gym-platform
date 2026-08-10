package com.gym.groupclass.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClassSessionTransitionPolicyTests {
    @Test
    void openRequiresScheduled() {
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanOpen(
                        ClassSessionStatus.SCHEDULED
                )
        );

        assertThrows(
                DomainException.class,
                () -> ClassSessionTransitionPolicy.requireCanOpen(
                        ClassSessionStatus.OPEN_FOR_BOOKING
                )
        );
    }

    @Test
    void startAcceptsOpenAndFullSessions() {
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanStart(
                        ClassSessionStatus.OPEN_FOR_BOOKING
                )
        );
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanStart(
                        ClassSessionStatus.FULL
                )
        );
        assertThrows(
                DomainException.class,
                () -> ClassSessionTransitionPolicy.requireCanStart(
                        ClassSessionStatus.SCHEDULED
                )
        );
    }

    @Test
    void completeRequiresOngoing() {
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanComplete(
                        ClassSessionStatus.ONGOING
                )
        );
        assertThrows(
                DomainException.class,
                () -> ClassSessionTransitionPolicy.requireCanComplete(
                        ClassSessionStatus.FULL
                )
        );
    }

    @Test
    void cancelAcceptsSessionsBeforeTheyStart() {
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanCancel(
                        ClassSessionStatus.SCHEDULED
                )
        );
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanCancel(
                        ClassSessionStatus.OPEN_FOR_BOOKING
                )
        );
        assertDoesNotThrow(
                () -> ClassSessionTransitionPolicy.requireCanCancel(
                        ClassSessionStatus.FULL
                )
        );
        assertThrows(
                DomainException.class,
                () -> ClassSessionTransitionPolicy.requireCanCancel(
                        ClassSessionStatus.ONGOING
                )
        );
    }
}
