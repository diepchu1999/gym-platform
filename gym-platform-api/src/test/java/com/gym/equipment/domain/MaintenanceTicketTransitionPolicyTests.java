package com.gym.equipment.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MaintenanceTicketTransitionPolicyTests {
    @Test
    void allowsOnlyTheExplicitLifecycle() {
        assertDoesNotThrow(() -> transition("NEW", "ASSIGNED"));
        assertDoesNotThrow(() -> transition("ASSIGNED", "IN_PROGRESS"));
        assertDoesNotThrow(() -> transition("IN_PROGRESS", "WAITING_CUSTOMER"));
        assertDoesNotThrow(() -> transition("WAITING_CUSTOMER", "RESOLVED"));
        assertDoesNotThrow(() -> transition("RESOLVED", "CLOSED"));
    }

    @Test
    void rejectsSkippedAndTerminalTransitions() {
        assertThrows(DomainException.class, () -> transition("NEW", "IN_PROGRESS"));
        assertThrows(DomainException.class, () -> transition("IN_PROGRESS", "RESOLVED"));
        assertThrows(DomainException.class, () -> transition("CLOSED", "ASSIGNED"));
    }

    private static void transition(String current, String target) {
        MaintenanceTicketTransitionPolicy.requireTransition(
                MaintenanceTicketStatus.valueOf(current),
                MaintenanceTicketStatus.valueOf(target)
        );
    }
}
