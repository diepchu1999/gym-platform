package com.gym.membership.api;

import com.gym.membership.domain.MembershipStatus;
import com.gym.membership.domain.PackageType;

import java.time.OffsetDateTime;

public record MembershipRef(
        long id,
        String code,
        long packagePlanId,
        MembershipStatus status,
        OffsetDateTime effectiveTo,
        PackageType packageType,
        Integer dailyCheckinLimit
) {
}
