package com.gym.membership.api;

import java.time.OffsetDateTime;

public interface PrivateRoomEntitlementDirectory {
    PrivateRoomEntitlementRef findPrivateRoomEntitlement(long memberId, OffsetDateTime at);
}
