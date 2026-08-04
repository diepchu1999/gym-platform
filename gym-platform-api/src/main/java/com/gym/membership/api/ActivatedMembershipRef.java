package com.gym.membership.api;

import java.time.OffsetDateTime;

public record ActivatedMembershipRef(
        long id,
        String code,
        String memberCode,
        String packagePlanCode,
        String contractCode,
        String saleBranchCode,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo
) {
}
