package com.gym.crm.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CareTaskTransitionPolicyTests {
    @Test
    void allowsStartThenCompleteAndCancellationOnlyWhileOpen() {
        assertDoesNotThrow(() -> CareTaskTransitionPolicy.requireTransition(
                CareTaskStatus.OPEN, CareTaskStatus.IN_PROGRESS
        ));
        assertDoesNotThrow(() -> CareTaskTransitionPolicy.requireTransition(
                CareTaskStatus.IN_PROGRESS, CareTaskStatus.DONE
        ));
        assertDoesNotThrow(() -> CareTaskTransitionPolicy.requireTransition(
                CareTaskStatus.OPEN, CareTaskStatus.CANCELLED
        ));
        assertDoesNotThrow(() -> CareTaskTransitionPolicy.requireTransition(
                CareTaskStatus.IN_PROGRESS, CareTaskStatus.CANCELLED
        ));
    }

    @Test
    void rejectsSkippedAndTerminalTransitions() {
        assertThrows(DomainException.class, () -> CareTaskTransitionPolicy.requireTransition(
                CareTaskStatus.OPEN, CareTaskStatus.DONE
        ));
        assertThrows(DomainException.class, () -> CareTaskTransitionPolicy.requireTransition(
                CareTaskStatus.DONE, CareTaskStatus.IN_PROGRESS
        ));
    }
}
