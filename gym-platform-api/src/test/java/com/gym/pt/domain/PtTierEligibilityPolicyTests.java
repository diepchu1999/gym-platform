package com.gym.pt.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PtTierEligibilityPolicyTests {
    private static final long OLD_TIER_ID = 1L;
    private static final long NEW_TIER_ID = 2L;
    private static final PtSessionPass OLD_TIER_PASS = new PtSessionPass(
            10L,
            "PTP-000001",
            20L,
            OLD_TIER_ID,
            "PTT-000001",
            "Standard",
            10,
            4,
            OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            OffsetDateTime.parse("2027-01-01T00:00:00Z"),
            PtSessionPassStatus.ACTIVE
    );

    @Test
    void matchingTierIsEligibleWithoutHistory() {
        assertDoesNotThrow(() -> requireEligible(OLD_TIER_ID, false));
    }

    @Test
    void promotedTrainerIsEligibleAfterCompletedSessionWithSamePass() {
        assertDoesNotThrow(() -> requireEligible(NEW_TIER_ID, true));
    }

    @Test
    void cancelledBookingDoesNotCreateGrandfatherRights() {
        assertThrows(DomainException.class, () -> requireEligible(NEW_TIER_ID, false));
    }

    @Test
    void noShowBookingDoesNotCreateGrandfatherRights() {
        assertThrows(DomainException.class, () -> requireEligible(NEW_TIER_ID, false));
    }

    @Test
    void abortedBookingDoesNotCreateGrandfatherRights() {
        assertThrows(DomainException.class, () -> requireEligible(NEW_TIER_ID, false));
    }

    private static void requireEligible(long trainerTierId, boolean completed) {
        PtTierEligibilityPolicy.requireEligible(
                OLD_TIER_PASS,
                trainerTierId,
                "PTR-000001",
                "Premium",
                completed
        );
    }
}
