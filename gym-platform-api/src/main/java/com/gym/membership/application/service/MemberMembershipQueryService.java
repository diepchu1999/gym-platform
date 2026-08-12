package com.gym.membership.application.service;

import com.gym.membership.api.MemberMembershipDirectory;
import com.gym.membership.api.MemberMembershipRef;
import com.gym.membership.application.port.out.ReadMembershipPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
class MemberMembershipQueryService implements MemberMembershipDirectory {
    private final ReadMembershipPort readPort;

    MemberMembershipQueryService(ReadMembershipPort readPort) {
        this.readPort = readPort;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberMembershipRef> findActiveForMember(long memberId) {
        if (memberId <= 0) {
            throw DomainException.validation("memberId must be positive");
        }
        return readPort.findActiveMemberView(memberId);
    }
}
