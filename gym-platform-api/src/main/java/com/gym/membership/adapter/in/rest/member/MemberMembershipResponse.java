package com.gym.membership.adapter.in.rest.member;

import com.gym.membership.api.MemberMembershipRef;

import java.time.OffsetDateTime;

public record MemberMembershipResponse(
        String code,
        String packagePlanCode,
        String packagePlanName,
        String packageType,
        String status,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo
) {
    static MemberMembershipResponse from(MemberMembershipRef membership) {
        return membership == null ? null : new MemberMembershipResponse(
                membership.code(),
                membership.packagePlanCode(),
                membership.packagePlanName(),
                membership.packageType(),
                membership.status(),
                membership.effectiveFrom(),
                membership.effectiveTo()
        );
    }
}
