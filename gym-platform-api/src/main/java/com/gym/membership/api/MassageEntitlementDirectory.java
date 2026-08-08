package com.gym.membership.api;

import java.time.OffsetDateTime;

public interface MassageEntitlementDirectory {
    MassageEntitlementRef findMassageEntitlement(long memberId, OffsetDateTime at);
}
