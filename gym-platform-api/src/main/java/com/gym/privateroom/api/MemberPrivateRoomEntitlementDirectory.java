package com.gym.privateroom.api;

import java.time.OffsetDateTime;

public interface MemberPrivateRoomEntitlementDirectory {
    MemberPrivateRoomEntitlementRef findCurrent(long memberId, OffsetDateTime at);
}
