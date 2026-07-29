package com.gym.kyc.application.service;

import com.gym.kyc.application.command.ActivateTrialCommand;
import com.gym.kyc.application.port.in.ActivateTrialUseCase;
import com.gym.kyc.application.port.out.ReadKycRequestPort;
import com.gym.kyc.application.port.out.ReadTrialUsagePort;
import com.gym.kyc.application.port.out.WriteTrialUsagePort;
import com.gym.kyc.application.view.TrialActivationDetail;
import com.gym.kyc.domain.KycRequest;
import com.gym.kyc.domain.TrialUsage;
import com.gym.kyc.domain.TrialUsageStatus;
import com.gym.membership.api.MembershipProvisioning;
import com.gym.membership.api.TrialMembershipRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class TrialCommandService implements ActivateTrialUseCase {
    private static final int TRIAL_DURATION_DAYS = 7;

    private final ReadKycRequestPort readKycRequestPort;
    private final ReadTrialUsagePort readTrialUsagePort;
    private final WriteTrialUsagePort writeTrialUsagePort;
    private final KycMemberResolver memberResolver;
    private final MembershipProvisioning membershipProvisioning;
    private final BranchAuthorizationService authorizationService;
    private final Clock clock;

    TrialCommandService(
            ReadKycRequestPort readKycRequestPort,
            ReadTrialUsagePort readTrialUsagePort,
            WriteTrialUsagePort writeTrialUsagePort,
            KycMemberResolver memberResolver,
            MembershipProvisioning membershipProvisioning,
            BranchAuthorizationService authorizationService,
            Clock clock
    ) {
        this.readKycRequestPort = readKycRequestPort;
        this.readTrialUsagePort = readTrialUsagePort;
        this.writeTrialUsagePort = writeTrialUsagePort;
        this.memberResolver = memberResolver;
        this.membershipProvisioning = membershipProvisioning;
        this.authorizationService = authorizationService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public TrialActivationDetail handle(ActivateTrialCommand command) {
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byCode(command.memberCode());
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                command.saleBranchCode(),
                SecurityPermission.PACKAGE_SELL
        );
        requireEligibleMemberStatus(memberContext.member().status().name());

        KycRequest approvedKyc = readKycRequestPort.findApprovedByMemberId(
                        memberContext.member().id()
                )
                .orElseThrow(() -> DomainException.validation(
                        "An approved KYC request is required before trial activation"
                ));

        OffsetDateTime trialStartedAt = OffsetDateTime.now(clock);
        OffsetDateTime trialEndedAt = trialStartedAt.plusDays(TRIAL_DURATION_DAYS);
        // TODO: expire trial_usage and its membership after trialEndedAt.
        insertTrialUsage(
                memberContext.member().id(),
                approvedKyc.identityNumberHash(),
                trialStartedAt,
                trialEndedAt
        );

        TrialMembershipRef membership = membershipProvisioning.createTrial(
                memberContext.member().id(),
                command.saleBranchCode(),
                trialStartedAt,
                trialEndedAt
        );
        TrialUsage trialUsage = readTrialUsagePort.findByMemberId(memberContext.member().id())
                .orElseThrow(() -> DomainException.notFound(
                        "Trial usage could not be reloaded for member: " + command.memberCode()
                ));

        return TrialActivationDetail.fromDomain(
                trialUsage,
                memberContext.member().code(),
                approvedKyc.identityNumberMasked(),
                membership
        );
    }

    private void insertTrialUsage(
            long memberId,
            String identityNumberHash,
            OffsetDateTime trialStartedAt,
            OffsetDateTime trialEndedAt
    ) {
        try {
            writeTrialUsagePort.insert(new WriteTrialUsagePort.NewTrialUsage(
                    memberId,
                    identityNumberHash,
                    trialStartedAt,
                    trialEndedAt,
                    TrialUsageStatus.ACTIVE
            ));
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, "ux_trial_member_once")) {
                throw DomainException.conflict("Member has already used the trial package");
            }
            if (SqlErrors.mentionsConstraint(
                    exception,
                    "trial_usage_identity_number_hash_key"
            )) {
                throw DomainException.conflict("CCCD has already been used for a trial package");
            }
            if (SqlErrors.isUniqueViolation(exception)) {
                throw DomainException.conflict("Trial package has already been used");
            }
            throw exception;
        }
    }

    private static void requireEligibleMemberStatus(String status) {
        boolean eligible = "REGISTERED".equals(status)
                || "KYC_PENDING".equals(status)
                || "ACTIVE".equals(status);
        if (!eligible) {
            throw DomainException.validation(
                    "Member is not eligible for trial activation (status=" + status + ")"
            );
        }
    }
}
