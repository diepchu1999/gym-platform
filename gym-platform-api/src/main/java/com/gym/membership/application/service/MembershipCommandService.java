package com.gym.membership.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberLifecycle;
import com.gym.member.api.MemberRef;
import com.gym.membership.application.command.CreateMembershipCommand;
import com.gym.membership.application.command.UpdateMembershipStatusCommand;
import com.gym.membership.application.port.in.CreateMembershipUseCase;
import com.gym.membership.application.port.in.UpdateMembershipStatusUseCase;
import com.gym.membership.application.port.out.ReadMembershipPort;
import com.gym.membership.application.port.out.ReadPackagePlanPort;
import com.gym.membership.application.port.out.WriteMembershipPort;
import com.gym.membership.application.view.MembershipDetail;
import com.gym.membership.api.MembershipProvisioning;
import com.gym.membership.api.TrialMembershipRef;
import com.gym.membership.domain.Membership;
import com.gym.membership.domain.MembershipStatus;
import com.gym.membership.domain.PackagePlan;
import com.gym.membership.domain.PackageType;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
class MembershipCommandService implements
        CreateMembershipUseCase,
        UpdateMembershipStatusUseCase,
        MembershipProvisioning {
    private final ReadMembershipPort readMembershipPort;
    private final WriteMembershipPort writeMembershipPort;
    private final ReadPackagePlanPort readPackagePlanPort;
    private final MemberDirectory memberDirectory;
    private final MemberLifecycle memberLifecycle;
    private final BranchDirectory branchDirectory;
    private final MembershipDetailAssembler assembler;
    private final String trialPackagePlanCode;

    MembershipCommandService(
            ReadMembershipPort readMembershipPort,
            WriteMembershipPort writeMembershipPort,
            ReadPackagePlanPort readPackagePlanPort,
            MemberDirectory memberDirectory,
            MemberLifecycle memberLifecycle,
            BranchDirectory branchDirectory,
            MembershipDetailAssembler assembler,
            @Value("${membership.trial.package-plan-code}") String trialPackagePlanCode
    ) {
        this.readMembershipPort = readMembershipPort;
        this.writeMembershipPort = writeMembershipPort;
        this.readPackagePlanPort = readPackagePlanPort;
        this.memberDirectory = memberDirectory;
        this.memberLifecycle = memberLifecycle;
        this.branchDirectory = branchDirectory;
        this.assembler = assembler;
        this.trialPackagePlanCode = trialPackagePlanCode;
    }

    @Override
    @Transactional
    public MembershipDetail handle(CreateMembershipCommand command) {
        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation("memberCode not found: " + command.memberCode()));
        BranchRef branch = branchDirectory.findRefByCode(command.saleBranchCode())
                .orElseThrow(() -> DomainException.validation("saleBranchCode not found: " + command.saleBranchCode()));
        PackagePlan packagePlan = readPackagePlanPort.findByCode(command.packagePlanCode())
                .orElseThrow(() -> DomainException.validation(
                        "packagePlanCode not found: " + command.packagePlanCode()
                ));

        if (!packagePlan.active()) {
            throw DomainException.validation("Package plan is inactive: " + packagePlan.code());
        }

        OffsetDateTime effectiveTo = calculateEffectiveTo(command.effectiveFrom(), packagePlan.durationDays());
        String membershipCode = MembershipCodeGenerator.next();

        writeMembershipPort.insert(new WriteMembershipPort.NewMembership(
                membershipCode,
                member.id(),
                packagePlan.id(),
                null,
                branch.id(),
                MembershipStatus.PENDING_PAYMENT,
                command.effectiveFrom(),
                effectiveTo
        ));

        return assembler.toDetail(reload(membershipCode));
    }

    @Override
    @Transactional
    public MembershipDetail handle(String code, UpdateMembershipStatusCommand command) {
        String normalizedCode = Validations.requireText(code, "code");
        Membership membership = readMembershipPort.getByCode(normalizedCode)
                .orElseThrow(() -> DomainException.notFound("Membership not found: " + normalizedCode));

        MembershipStatus current = membership.status();
        MembershipStatus target = command.status();
        if (!current.canTransitionTo(target)) {
            throw DomainException.validation(
                    "Invalid membership status transition: " + current + " -> " + target
            );
        }

        if (target == MembershipStatus.ACTIVE) {
            PackagePlan packagePlan = readPackagePlanPort.findById(membership.packagePlanId())
                    .orElseThrow(() -> DomainException.notFound(
                            "Package plan not found for membership: " + membership.packagePlanId()
                    ));
            if (!packagePlan.active()) {
                throw DomainException.validation("Cannot activate membership for inactive package plan: " + packagePlan.code());
            }
        }

        // Guarded update: only transition if the row still holds the status we validated against.
        // 0 rows => a concurrent request already moved it, so this transition is no longer valid.
        int updated = writeMembershipPort.updateStatus(normalizedCode, current, target);
        if (updated == 0) {
            throw DomainException.conflict("Membership status changed concurrently, please retry: " + normalizedCode);
        }
        if (target == MembershipStatus.ACTIVE) {
            memberLifecycle.markActiveOnMembershipActivation(membership.memberId());
        }
        return assembler.toDetail(reload(normalizedCode));
    }

    @Override
    @Transactional
    public TrialMembershipRef createTrial(
            long memberId,
            String saleBranchCode,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        MemberRef member = memberDirectory.findRefById(memberId)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + memberId));
        BranchRef branch = branchDirectory.findRefByCode(saleBranchCode)
                .orElseThrow(() -> DomainException.validation(
                        "saleBranchCode not found: " + saleBranchCode
                ));
        PackagePlan packagePlan = readPackagePlanPort.findByCode(trialPackagePlanCode)
                .orElseThrow(() -> DomainException.validation(
                        "Configured trial package plan not found: " + trialPackagePlanCode
                ));
        validateTrialPackagePlan(packagePlan, effectiveFrom, effectiveTo);

        String membershipCode = MembershipCodeGenerator.next();
        writeMembershipPort.insert(new WriteMembershipPort.NewMembership(
                membershipCode,
                member.id(),
                packagePlan.id(),
                null,
                branch.id(),
                MembershipStatus.ACTIVE,
                effectiveFrom,
                effectiveTo
        ));
        memberLifecycle.markActiveOnMembershipActivation(member.id());

        return new TrialMembershipRef(
                membershipCode,
                packagePlan.code(),
                branch.code(),
                effectiveFrom,
                effectiveTo
        );
    }

    private Membership reload(String code) {
        return readMembershipPort.getByCode(code)
                .orElseThrow(() -> DomainException.notFound("Membership could not be reloaded: " + code));
    }

    private static OffsetDateTime calculateEffectiveTo(OffsetDateTime effectiveFrom, Integer durationDays) {
        if (durationDays == null) {
            return null;
        }
        return effectiveFrom.plusDays(durationDays);
    }

    private static void validateTrialPackagePlan(
            PackagePlan packagePlan,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        if (!packagePlan.active()) {
            throw DomainException.validation(
                    "Configured trial package plan is inactive: " + packagePlan.code()
            );
        }
        if (packagePlan.packageType() != PackageType.TRIAL) {
            throw DomainException.validation(
                    "Configured trial package plan must have type TRIAL: " + packagePlan.code()
            );
        }
        if (packagePlan.price().signum() != 0) {
            throw DomainException.validation(
                    "Configured trial package plan must be free: " + packagePlan.code()
            );
        }
        if (!Integer.valueOf(7).equals(packagePlan.durationDays())) {
            throw DomainException.validation(
                    "Configured trial package plan must have durationDays=7: " + packagePlan.code()
            );
        }
        if (!Integer.valueOf(1).equals(packagePlan.dailyCheckinLimit())) {
            throw DomainException.validation(
                    "Configured trial package plan must have dailyCheckinLimit=1: "
                            + packagePlan.code()
            );
        }
        OffsetDateTime expectedEffectiveTo = effectiveFrom.plusDays(packagePlan.durationDays());
        if (!expectedEffectiveTo.isEqual(effectiveTo)) {
            throw DomainException.validation("Trial membership effective period must be exactly 7 days");
        }
    }
}
