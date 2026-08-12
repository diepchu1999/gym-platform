package com.gym.member.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.UserAccountRef;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.domain.Member;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
class MemberAccountLinkTransaction {
    private final ReadMemberPort readMemberPort;
    private final WriteMemberPort writeMemberPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;

    MemberAccountLinkTransaction(
            ReadMemberPort readMemberPort,
            WriteMemberPort writeMemberPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder
    ) {
        this.readMemberPort = readMemberPort;
        this.writeMemberPort = writeMemberPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
    }

    @Transactional
    LinkResult link(String memberCode, String keycloakUserId, UserAccountRef account) {
        String requiredCode = Validations.requireText(memberCode, "memberCode");
        Member member = readMemberPort.getByCode(requiredCode)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + requiredCode));
        BranchRef homeBranch = branchDirectory.findRefById(member.homeBranchId())
                .orElseThrow(() -> DomainException.notFound("Home branch not found for member: " + requiredCode));
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                keycloakUserId,
                homeBranch.code(),
                SecurityPermission.MEMBER_ACCOUNT_PROVISION
        );

        requireAccountStillMatchesMember(member, account);
        boolean newlyLinked = member.userAccountId() == null;
        if (!newlyLinked && !member.userAccountId().equals(account.id())) {
            throw DomainException.conflict("Member is already linked to another user account");
        }

        readMemberPort.findRefByUserAccountId(account.id())
                .filter(linked -> linked.id() != member.id())
                .ifPresent(linked -> {
                    throw DomainException.conflict(
                            "User account is already linked to another member: " + linked.code()
                    );
                });

        int linked = writeMemberPort.linkUserAccount(member.id(), account.id());
        if (linked == 0) {
            throw DomainException.conflict("Member account link changed concurrently, please retry");
        }

        auditRecorder.record(AuditRecord.staffAction(
                actor,
                newlyLinked ? "MEMBER_ACCOUNT_PROVISIONED" : "MEMBER_ACCOUNT_REINVITE_STARTED",
                "MEMBER",
                member.id(),
                member.code(),
                member.homeBranchId(),
                null,
                new MemberAccountAuditSnapshot(true, true)
        ));
        return new LinkResult(member.code(), account.keycloakUserId(), newlyLinked);
    }

    record LinkResult(String memberCode, UUID keycloakUserId, boolean newlyLinked) {
    }

    private static void requireAccountStillMatchesMember(Member member, UserAccountRef account) {
        if (!"MEMBER".equals(account.accountType())
                || !"ACTIVE".equals(account.status())
                || !member.phone().equals(account.username())
                || member.email() == null
                || account.email() == null
                || !member.email().equalsIgnoreCase(account.email())) {
            throw DomainException.conflict(
                    "Member login identifiers changed during account provisioning, please retry"
            );
        }
    }

    private record MemberAccountAuditSnapshot(
            boolean loginAccountLinked,
            boolean setupEmailRequired
    ) {
    }
}
