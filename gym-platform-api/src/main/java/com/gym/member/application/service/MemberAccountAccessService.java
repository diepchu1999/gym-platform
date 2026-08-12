package com.gym.member.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.domain.Member;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MemberAccountAccessService {
    private final ReadMemberPort readMemberPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;

    MemberAccountAccessService(
            ReadMemberPort readMemberPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.readMemberPort = readMemberPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
    }

    @Transactional(readOnly = true)
    ProvisioningTarget authorize(String memberCode, String keycloakUserId) {
        String requiredCode = Validations.requireText(memberCode, "memberCode");
        Member member = readMemberPort.getByCode(requiredCode)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + requiredCode));
        BranchRef homeBranch = branchDirectory.findRefById(member.homeBranchId())
                .orElseThrow(() -> DomainException.notFound("Home branch not found for member: " + requiredCode));
        authorizationService.requireBranchPermission(
                keycloakUserId,
                homeBranch.code(),
                SecurityPermission.MEMBER_ACCOUNT_PROVISION
        );
        return new ProvisioningTarget(member.code(), member.phone(), member.email());
    }

    record ProvisioningTarget(String memberCode, String phone, String email) {
    }
}
