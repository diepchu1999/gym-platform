package com.gym.crm.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CrmTicketTransitionPolicyTests {
    @Test
    void allowsAssignmentProgressWaitingResolutionAndClosure() {
        assertAllowed(CrmTicketStatus.NEW, CrmTicketStatus.ASSIGNED);
        assertAllowed(CrmTicketStatus.ASSIGNED, CrmTicketStatus.IN_PROGRESS);
        assertAllowed(CrmTicketStatus.IN_PROGRESS, CrmTicketStatus.WAITING_CUSTOMER);
        assertAllowed(CrmTicketStatus.WAITING_CUSTOMER, CrmTicketStatus.IN_PROGRESS);
        assertAllowed(CrmTicketStatus.IN_PROGRESS, CrmTicketStatus.RESOLVED);
        assertAllowed(CrmTicketStatus.WAITING_CUSTOMER, CrmTicketStatus.RESOLVED);
        assertAllowed(CrmTicketStatus.RESOLVED, CrmTicketStatus.CLOSED);
    }

    @Test
    void rejectsSkippedAndTerminalTransitions() {
        assertThrows(DomainException.class, () -> CrmTicketTransitionPolicy.requireTransition(
                CrmTicketStatus.NEW, CrmTicketStatus.IN_PROGRESS
        ));
        assertThrows(DomainException.class, () -> CrmTicketTransitionPolicy.requireTransition(
                CrmTicketStatus.CLOSED, CrmTicketStatus.ASSIGNED
        ));
    }

    private static void assertAllowed(CrmTicketStatus current, CrmTicketStatus target) {
        assertDoesNotThrow(() -> CrmTicketTransitionPolicy.requireTransition(current, target));
    }
}
