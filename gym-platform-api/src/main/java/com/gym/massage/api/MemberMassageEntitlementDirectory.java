package com.gym.massage.api;

import java.time.OffsetDateTime;

public interface MemberMassageEntitlementDirectory {
    MemberMassageEntitlementRef findCurrent(long memberId, OffsetDateTime at);
}
