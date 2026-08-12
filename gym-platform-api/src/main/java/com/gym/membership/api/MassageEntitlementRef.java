package com.gym.membership.api;

import java.time.OffsetDateTime;

public record MassageEntitlementRef(
        boolean vip,
        int freeSessionsPerWeek,
        Long sourceMembershipId,
        OffsetDateTime sourceMembershipValidTo
) {
    public MassageEntitlementRef(boolean vip, int freeSessionsPerWeek) {
        this(vip, freeSessionsPerWeek, null, null);
    }
}
