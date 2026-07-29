package com.gym.membership.api;

import java.time.OffsetDateTime;

public record TrialMembershipRef(
        String membershipCode,
        String packagePlanCode,
        String saleBranchCode,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo
) {
}
