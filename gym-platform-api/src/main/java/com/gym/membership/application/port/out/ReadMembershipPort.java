package com.gym.membership.application.port.out;

import com.gym.membership.api.MembershipRef;
import com.gym.membership.api.MemberMembershipRef;
import com.gym.membership.api.MassageEntitlementRef;
import com.gym.membership.api.PrivateRoomEntitlementRef;
import com.gym.membership.domain.Membership;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadMembershipPort {
    Optional<Membership> getByCode(String code);

    Optional<Membership> findByContractId(long contractId);

    List<Membership> listByMemberId(long memberId);

    boolean hasActiveMembership(long memberId);

    Optional<MembershipRef> findActiveByMember(long memberId);

    Optional<MemberMembershipRef> findActiveMemberView(long memberId);

    PrivateRoomEntitlementRef findPrivateRoomEntitlement(long memberId, OffsetDateTime at);

    MassageEntitlementRef findMassageEntitlement(long memberId, OffsetDateTime at);
}
