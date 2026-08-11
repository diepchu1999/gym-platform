package com.gym.crm.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LeadTransitionPolicyTests {
    @Test
    void allowsTheExplicitFunnelAndConversion() {
        assertAllowed(LeadStatus.NEW, LeadStatus.CONTACTED);
        assertAllowed(LeadStatus.CONTACTED, LeadStatus.INTERESTED);
        assertAllowed(LeadStatus.INTERESTED, LeadStatus.VISITED);
        assertAllowed(LeadStatus.VISITED, LeadStatus.TRIAL_REGISTERED);
        assertAllowed(LeadStatus.TRIAL_REGISTERED, LeadStatus.CONVERTED);
    }

    @Test
    void allowsLossFromAnyOpenStageButTreatsFinalStatusesAsTerminal() {
        for (LeadStatus status : new LeadStatus[]{
                LeadStatus.NEW, LeadStatus.CONTACTED, LeadStatus.INTERESTED,
                LeadStatus.VISITED, LeadStatus.TRIAL_REGISTERED
        }) {
            assertAllowed(status, LeadStatus.LOST);
        }
        assertRejected(LeadStatus.CONVERTED, LeadStatus.LOST);
        assertRejected(LeadStatus.LOST, LeadStatus.CONTACTED);
    }

    @Test
    void rejectsSkippedFunnelStages() {
        assertRejected(LeadStatus.NEW, LeadStatus.INTERESTED);
        assertRejected(LeadStatus.CONTACTED, LeadStatus.CONVERTED);
    }

    private static void assertAllowed(LeadStatus current, LeadStatus target) {
        assertDoesNotThrow(() -> LeadTransitionPolicy.requireTransition(current, target));
    }

    private static void assertRejected(LeadStatus current, LeadStatus target) {
        assertThrows(
                DomainException.class,
                () -> LeadTransitionPolicy.requireTransition(current, target)
        );
    }
}
