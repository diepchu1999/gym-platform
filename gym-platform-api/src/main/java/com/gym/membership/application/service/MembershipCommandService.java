package com.gym.membership.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberLifecycle;
import com.gym.member.api.MemberRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.membership.api.ActivatedMembershipRef;
import com.gym.membership.application.command.UpdateMembershipStatusCommand;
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
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
class MembershipCommandService implements
        UpdateMembershipStatusUseCase,
        MembershipProvisioning {
    private static final Set<PackageType> PAID_MAIN_PACKAGE_TYPES = Set.of(
            PackageType.MONTHLY,
            PackageType.QUARTERLY,
            PackageType.YEARLY,
            PackageType.VIP,
            PackageType.STUDENT
    );
    private final ReadMembershipPort readMembershipPort;
    private final WriteMembershipPort writeMembershipPort;
    private final ReadPackagePlanPort readPackagePlanPort;
    private final MemberDirectory memberDirectory;
    private final MemberLifecycle memberLifecycle;
    private final BranchDirectory branchDirectory;
    private final MembershipDetailAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final String trialPackagePlanCode;

    MembershipCommandService(
            ReadMembershipPort readMembershipPort,
            WriteMembershipPort writeMembershipPort,
            ReadPackagePlanPort readPackagePlanPort,
            MemberDirectory memberDirectory,
            MemberLifecycle memberLifecycle,
            BranchDirectory branchDirectory,
            MembershipDetailAssembler assembler,
            OutboxRecorder outboxRecorder,
            @Value("${membership.trial.package-plan-code}") String trialPackagePlanCode
    ) {
        this.readMembershipPort = readMembershipPort;
        this.writeMembershipPort = writeMembershipPort;
        this.readPackagePlanPort = readPackagePlanPort;
        this.memberDirectory = memberDirectory;
        this.memberLifecycle = memberLifecycle;
        this.branchDirectory = branchDirectory;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.trialPackagePlanCode = trialPackagePlanCode;
    }

    @Override
    @Transactional
    public ActivatedMembershipRef activatePaidContract(
            long memberId,
            long packagePlanId,
            long contractId,
            String contractCode,
            long saleBranchId,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        requirePositiveId(memberId, "memberId");
        requirePositiveId(packagePlanId, "packagePlanId");
        requirePositiveId(contractId, "contractId");
        requirePositiveId(saleBranchId, "saleBranchId");
        String normalizedContractCode = Validations.requireText(contractCode, "contractCode");
        if (effectiveFrom == null || effectiveTo == null || !effectiveTo.isAfter(effectiveFrom)) {
            throw DomainException.validation("Paid membership effective period is invalid");
        }

        MemberRef member = memberDirectory.findRefById(memberId)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + memberId));
        BranchRef branch = branchDirectory.findRefById(saleBranchId)
                .orElseThrow(() -> DomainException.notFound("Sale branch not found: " + saleBranchId));
        PackagePlan packagePlan = readPackagePlanPort.findById(packagePlanId)
                .orElseThrow(() -> DomainException.notFound(
                        "Package plan not found: " + packagePlanId
                ));
        validatePaidPackagePeriod(packagePlan, effectiveFrom, effectiveTo);

        Optional<WriteMembershipPort.InsertedMembership> inserted =
                writeMembershipPort.insertPaid(new WriteMembershipPort.NewMembership(
                        member.id(),
                        packagePlan.id(),
                        contractId,
                        branch.id(),
                        MembershipStatus.PENDING_PAYMENT,
                        effectiveFrom,
                        effectiveTo
                ));
        if (inserted.isEmpty()) {
            Membership existing = readMembershipPort.findByContractId(contractId)
                    .orElseThrow(() -> DomainException.conflict(
                            "Membership activation for contract is still in progress"
                    ));
            requireSamePaidMembership(
                    existing,
                    contractId,
                    member.id(),
                    packagePlan.id(),
                    branch.id(),
                    effectiveFrom,
                    effectiveTo
            );
            return toActivatedRef(
                    existing,
                    member,
                    packagePlan,
                    normalizedContractCode,
                    branch
            );
        }

        if (writeMembershipPort.updateStatus(
                inserted.get().code(),
                MembershipStatus.PENDING_PAYMENT,
                MembershipStatus.ACTIVE
        ) == 0) {
            throw DomainException.conflict(
                    "Membership could not move from PENDING_PAYMENT to ACTIVE"
            );
        }
        memberLifecycle.markActiveOnMembershipActivation(member.id());

        Membership activated = reload(inserted.get().code());
        outboxRecorder.record(
                "membership",
                activated.id(),
                "MembershipActivated",
                Map.of(
                        "eventVersion", 1,
                        "membershipCode", activated.code(),
                        "memberCode", member.code(),
                        "packagePlanCode", packagePlan.code(),
                        "contractCode", normalizedContractCode,
                        "saleBranchCode", branch.code(),
                        "effectiveFrom", effectiveFrom.toString(),
                        "effectiveTo", effectiveTo.toString()
                )
        );
        return toActivatedRef(
                activated,
                member,
                packagePlan,
                normalizedContractCode,
                branch
        );
    }

    @Override
    @Transactional
    public MembershipDetail handle(String code, UpdateMembershipStatusCommand command) {
        String normalizedCode = Validations.requireText(code, "code");
        Membership membership = readMembershipPort.getByCode(normalizedCode)
                .orElseThrow(() -> DomainException.notFound("Membership not found: " + normalizedCode));

        MembershipStatus current = membership.status();
        MembershipStatus target = command.status();
        if (!current.canBeManuallyTransitionedTo(target)) {
            throw DomainException.validation(
                    "Invalid membership status transition: " + current + " -> " + target
            );
        }

        // Guarded update: only transition if the row still holds the status we validated against.
        // 0 rows => a concurrent request already moved it, so this transition is no longer valid.
        int updated = writeMembershipPort.updateStatus(normalizedCode, current, target);
        if (updated == 0) {
            throw DomainException.conflict("Membership status changed concurrently, please retry: " + normalizedCode);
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

        WriteMembershipPort.InsertedMembership inserted = writeMembershipPort.insert(
                new WriteMembershipPort.NewMembership(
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
                inserted.code(),
                packagePlan.code(),
                branch.code(),
                effectiveFrom,
                effectiveTo
        );
    }

    private static void validatePaidPackagePeriod(
            PackagePlan packagePlan,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        if (!PAID_MAIN_PACKAGE_TYPES.contains(packagePlan.packageType())) {
            throw DomainException.validation(
                    "Paid membership requires a main package plan: " + packagePlan.code()
            );
        }
        if (packagePlan.durationDays() == null || packagePlan.durationDays() <= 0) {
            throw DomainException.validation(
                    "Paid package durationDays must be > 0: " + packagePlan.code()
            );
        }
        if (!effectiveFrom.plusDays(packagePlan.durationDays()).isEqual(effectiveTo)) {
            throw DomainException.validation(
                    "Paid membership effective period does not match package duration"
            );
        }
    }

    private static void requireSamePaidMembership(
            Membership membership,
            long contractId,
            long memberId,
            long packagePlanId,
            long saleBranchId,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        boolean same = membership.contractId() != null
                && membership.contractId() == contractId
                && membership.memberId() == memberId
                && membership.packagePlanId() == packagePlanId
                && membership.saleBranchId() == saleBranchId
                && membership.status() == MembershipStatus.ACTIVE
                && membership.effectiveFrom() != null
                && membership.effectiveFrom().isEqual(effectiveFrom)
                && membership.effectiveTo() != null
                && membership.effectiveTo().isEqual(effectiveTo);
        if (!same) {
            throw DomainException.conflict(
                    "Contract is already linked to a different or incomplete membership"
            );
        }
    }

    private static ActivatedMembershipRef toActivatedRef(
            Membership membership,
            MemberRef member,
            PackagePlan packagePlan,
            String contractCode,
            BranchRef branch
    ) {
        return new ActivatedMembershipRef(
                membership.id(),
                membership.code(),
                member.code(),
                packagePlan.code(),
                contractCode,
                branch.code(),
                membership.effectiveFrom(),
                membership.effectiveTo()
        );
    }

    private static void requirePositiveId(long value, String field) {
        if (value <= 0) {
            throw DomainException.validation(field + " must be positive");
        }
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
