package com.gym.member.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.application.command.RestoreMemberCommand;
import com.gym.member.application.port.in.RestoreMemberUseCase;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.application.view.MemberDetail;
import com.gym.member.domain.Member;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
class MemberRestorationService implements RestoreMemberUseCase {
    private final ReadMemberPort readPort;
    private final WriteMemberPort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;

    MemberRestorationService(
            ReadMemberPort readPort,
            WriteMemberPort writePort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
    }

    @Override
    @Transactional
    public MemberDetail handle(String memberCode, RestoreMemberCommand command) {
        String code = Validations.requireText(memberCode, "memberCode");
        Member current = requireMember(code);
        BranchRef branch = branchDirectory.findRefById(current.homeBranchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Member home branch no longer exists: " + code
                ));
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.MEMBER_STATUS_RESTORE
        );
        if (!current.status().canBeRestoredToActive()) {
            throw DomainException.conflict(
                    "Member cannot be restored from status " + current.status()
            );
        }
        if (writePort.restoreStatusByCode(code) == 0) {
            Member concurrent = requireMember(code);
            throw DomainException.conflict(
                    "Member status changed concurrently and cannot be restored (status="
                            + concurrent.status() + ")"
            );
        }
        Member restored = requireMember(code);
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                "MEMBER_STATUS_RESTORED",
                "member",
                restored.id(),
                restored.code(),
                restored.homeBranchId(),
                statusSnapshot(current.status(), command.reason()),
                statusSnapshot(restored.status(), command.reason())
        ));
        return MemberDetail.fromDomain(restored, branch.code(), branch.name());
    }

    private Member requireMember(String code) {
        return readPort.getByCode(code)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + code));
    }

    private static Map<String, Object> statusSnapshot(MemberStatus status, String reason) {
        return Map.of("status", status.name(), "reason", reason);
    }
}
