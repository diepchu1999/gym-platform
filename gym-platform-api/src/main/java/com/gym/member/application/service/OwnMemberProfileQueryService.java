package com.gym.member.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.application.port.in.GetOwnMemberProfileUseCase;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.view.OwnMemberProfile;
import com.gym.member.domain.Member;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class OwnMemberProfileQueryService implements GetOwnMemberProfileUseCase {
    private final MemberPrincipalService principalService;
    private final ReadMemberPort readMemberPort;
    private final BranchDirectory branchDirectory;

    OwnMemberProfileQueryService(
            MemberPrincipalService principalService,
            ReadMemberPort readMemberPort,
            BranchDirectory branchDirectory
    ) {
        this.principalService = principalService;
        this.readMemberPort = readMemberPort;
        this.branchDirectory = branchDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public OwnMemberProfile handle(String keycloakUserId) {
        MemberPrincipalRef principal = principalService.resolveMemberPrincipal(keycloakUserId);
        Member member = readMemberPort.getById(principal.id())
                .orElseThrow(() -> DomainException.notFound("Member profile not found"));
        BranchRef branch = branchDirectory.findRefById(member.homeBranchId())
                .orElseThrow(() -> DomainException.notFound("Home branch not found"));

        return new OwnMemberProfile(
                member.code(),
                member.fullName(),
                member.phone(),
                member.email(),
                member.gender(),
                member.dateOfBirth(),
                branch.code(),
                branch.name(),
                member.student(),
                member.status()
        );
    }
}
