package com.gym.membership.api;

import java.util.Optional;

public interface MemberMembershipDirectory {
    Optional<MemberMembershipRef> findActiveForMember(long memberId);
}
