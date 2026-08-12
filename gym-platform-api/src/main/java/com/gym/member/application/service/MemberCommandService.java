package com.gym.member.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberLifecycle;
import com.gym.member.application.command.CreateMemberCommand;
import com.gym.member.application.command.UpdateMemberCommand;
import com.gym.member.application.command.UpdateMemberStatusCommand;
import com.gym.member.application.port.in.CreateMemberUseCase;
import com.gym.member.application.port.in.UpdateMemberStatusUseCase;
import com.gym.member.application.port.in.UpdateMemberUseCase;
import com.gym.member.application.port.out.ReadMemberPort;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.application.view.MemberDetail;
import com.gym.member.domain.Member;
import com.gym.member.domain.MemberStatus;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

@Service
class MemberCommandService implements
        CreateMemberUseCase,
        UpdateMemberUseCase,
        UpdateMemberStatusUseCase,
        MemberLifecycle {
    private final ReadMemberPort readMemberPort;
    private final WriteMemberPort writeMemberPort;
    private final BranchDirectory branchDirectory;

    MemberCommandService(
            ReadMemberPort readMemberPort,
            WriteMemberPort writeMemberPort,
            BranchDirectory branchDirectory
    ) {
        this.readMemberPort = readMemberPort;
        this.writeMemberPort = writeMemberPort;
        this.branchDirectory = branchDirectory;
    }

    @Override
    @Transactional
    public MemberDetail handle(CreateMemberCommand command) {
        BranchRef homeBranch = branchDirectory.findRefByCode(command.homeBranchCode())
                .orElseThrow(() -> DomainException.validation(
                        "homeBranchCode not found: " + command.homeBranchCode()
                ));
        writeMemberPort.insert(command, homeBranch.id());

        Member created = readMemberPort.getByCode(command.code())
                .orElseThrow(() -> DomainException.notFound(
                        "Created member could not be reloaded: " + command.code()
                ));

        return MemberDetail.fromDomain(created, homeBranch.code(), homeBranch.name());
    }

    @Override
    @Transactional
    public MemberDetail handle(String code, UpdateMemberCommand command) {
        String normalizedCode = Validations.requireText(code, "code");
        Member current = getByCode(normalizedCode);
        if (current.userAccountId() != null
                && command.phone() != null
                && !current.phone().equals(command.phone())) {
            throw DomainException.conflict(
                    "Phone cannot be changed after the member login account is linked; use the Keycloak synchronization workflow"
            );
        }
        Long requestedHomeBranchId = resolveRequestedHomeBranchId(command.homeBranchCode());

        WriteMemberPort.MemberProfileUpdate update = new WriteMemberPort.MemberProfileUpdate(
                command.fullName(),
                command.phone(),
                command.email(),
                command.emailProvided(),
                command.gender(),
                command.genderProvided(),
                command.dateOfBirth(),
                command.dateOfBirthProvided(),
                requestedHomeBranchId
        );
        int updated = writeMemberPort.updateProfile(normalizedCode, update);
        if (updated == 0) {
            throw DomainException.notFound("Member not found: " + normalizedCode);
        }

        Member reloaded = getByCode(normalizedCode);
        BranchRef homeBranch = getHomeBranch(reloaded.homeBranchId(), normalizedCode);
        return MemberDetail.fromDomain(reloaded, homeBranch.code(), homeBranch.name());
    }

    @Override
    @Transactional
    public MemberDetail handle(String code, UpdateMemberStatusCommand command) {
        String normalizedCode = Validations.requireText(code, "code");
        Member current = getByCode(normalizedCode);
        MemberStatus target = command.status();
        if (!current.status().canTransitionTo(target)) {
            throw invalidTransition(current.status(), target);
        }

        int updated = writeMemberPort.updateStatusByCode(normalizedCode, current.status(), target);
        if (updated == 0) {
            throw DomainException.conflict("Member status changed concurrently, please retry: " + normalizedCode);
        }

        BranchRef homeBranch = getHomeBranch(current.homeBranchId(), normalizedCode);
        return MemberDetail.fromDomain(getByCode(normalizedCode), homeBranch.code(), homeBranch.name());
    }

    @Override
    @Transactional
    public void markKycPending(long memberId) {
        transitionLifecycle(
                memberId,
                MemberStatus.KYC_PENDING,
                "KYC submission",
                MemberStatus.REGISTERED
        );
    }

    @Override
    @Transactional
    public void markKycApproved(long memberId) {
        transitionLifecycle(
                memberId,
                MemberStatus.ACTIVE,
                "KYC approval",
                MemberStatus.REGISTERED,
                MemberStatus.KYC_PENDING
        );
    }

    @Override
    @Transactional
    public void markActiveOnMembershipActivation(long memberId) {
        transitionLifecycle(
                memberId,
                MemberStatus.ACTIVE,
                "membership activation",
                MemberStatus.REGISTERED,
                MemberStatus.KYC_PENDING
        );
    }

    @Override
    @Transactional
    public void markStudentVerified(long memberId) {
        MemberStatus current = getRefById(memberId).status();
        boolean allowed = current == MemberStatus.REGISTERED
                || current == MemberStatus.KYC_PENDING
                || current == MemberStatus.ACTIVE
                || current == MemberStatus.INACTIVE;
        if (!allowed) {
            throw DomainException.validation(
                    "Student verification cannot update member from status " + current
            );
        }
        writeMemberPort.markStudentVerified(memberId);
    }

    private void transitionLifecycle(
            long memberId,
            MemberStatus target,
            String operation,
            MemberStatus... allowedCurrentStatuses
    ) {
        MemberStatus current = getRefById(memberId).status();
        if (current == target) {
            return;
        }
        boolean allowed = Arrays.asList(allowedCurrentStatuses).contains(current);
        if (!allowed) {
            throw DomainException.validation(
                    operation + " cannot move member from status " + current + " to " + target
            );
        }
        int updated = writeMemberPort.updateStatusById(memberId, current, target);
        if (updated == 0) {
            throw DomainException.conflict("Member status changed concurrently, please retry");
        }
    }

    private Member getByCode(String code) {
        return readMemberPort.getByCode(code)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + code));
    }

    private com.gym.member.api.MemberRef getRefById(long memberId) {
        return readMemberPort.findRefById(memberId)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + memberId));
    }

    private Long resolveRequestedHomeBranchId(String requestedBranchCode) {
        if (requestedBranchCode == null) {
            return null;
        }
        return branchDirectory.findRefByCode(requestedBranchCode)
                .orElseThrow(() -> DomainException.validation(
                        "homeBranchCode not found: " + requestedBranchCode
                ))
                .id();
    }

    private BranchRef getHomeBranch(long branchId, String memberCode) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.notFound(
                        "Home branch not found for member: " + memberCode
                ));
    }

    private static DomainException invalidTransition(MemberStatus current, MemberStatus target) {
        return DomainException.validation("Invalid member status transition: " + current + " -> " + target);
    }
}
