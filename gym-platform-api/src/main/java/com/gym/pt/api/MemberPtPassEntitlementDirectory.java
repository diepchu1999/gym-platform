package com.gym.pt.api;

import java.time.OffsetDateTime;
import java.util.List;

public interface MemberPtPassEntitlementDirectory {
    List<MemberPtPassEntitlementRef> findActive(long memberId, OffsetDateTime at);
}
