package com.gym.groupclass.api;

import java.time.OffsetDateTime;
import java.util.List;

public interface MemberClassPassEntitlementDirectory {
    List<MemberClassPassEntitlementRef> findActive(long memberId, OffsetDateTime at);
}
