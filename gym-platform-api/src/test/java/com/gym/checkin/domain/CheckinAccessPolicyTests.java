package com.gym.checkin.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CheckinAccessPolicyTests {
    private final CheckinAccessPolicy policy = new CheckinAccessPolicy();

    @Test
    void activeTrialWithoutApprovedKycIsDenied() {
        CheckinDecision decision = policy.evaluate(
                true,
                "ACTIVE",
                new CheckinMembershipAccess(42L, "TRIAL", 1),
                false
        );

        assertFalse(decision.allowed());
        assertEquals(CheckinDeniedReason.KYC_REQUIRED, decision.deniedReason());
        assertEquals(CheckinType.TRIAL, decision.type());
        assertEquals(42L, decision.membershipId());
    }
}
