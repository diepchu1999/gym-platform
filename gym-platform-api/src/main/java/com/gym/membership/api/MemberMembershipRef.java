package com.gym.membership.api;

import java.time.OffsetDateTime;

public record MemberMembershipRef(
        String code,
        String packagePlanCode,
        String packagePlanName,
        String packageType,
        String status,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo
) {
}
