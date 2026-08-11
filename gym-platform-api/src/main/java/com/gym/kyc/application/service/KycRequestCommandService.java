package com.gym.kyc.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.kyc.application.command.ApproveKycRequestCommand;
import com.gym.kyc.application.command.RejectKycRequestCommand;
import com.gym.kyc.application.command.RequestKycResubmissionCommand;
import com.gym.kyc.application.command.SubmitKycRequestCommand;
import com.gym.kyc.application.port.in.ApproveKycRequestUseCase;
import com.gym.kyc.application.port.in.RejectKycRequestUseCase;
import com.gym.kyc.application.port.in.RequestKycResubmissionUseCase;
import com.gym.kyc.application.port.in.SubmitKycRequestUseCase;
import com.gym.kyc.application.port.out.ReadKycRequestPort;
import com.gym.kyc.application.port.out.WriteKycRequestPort;
import com.gym.kyc.application.view.KycRequestDetail;
import com.gym.kyc.domain.IdentityType;
import com.gym.kyc.domain.KycRequest;
import com.gym.kyc.domain.KycRequestStatus;
import com.gym.member.api.MemberLifecycle;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class KycRequestCommandService implements
        SubmitKycRequestUseCase,
        ApproveKycRequestUseCase,
        RejectKycRequestUseCase,
        RequestKycResubmissionUseCase {
    private final ReadKycRequestPort readKycRequestPort;
    private final WriteKycRequestPort writeKycRequestPort;
    private final KycMemberResolver memberResolver;
    private final MemberLifecycle memberLifecycle;
    private final BranchAuthorizationService authorizationService;
    private final IdentityNumberHasher identityNumberHasher;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    KycRequestCommandService(
            ReadKycRequestPort readKycRequestPort,
            WriteKycRequestPort writeKycRequestPort,
            KycMemberResolver memberResolver,
            MemberLifecycle memberLifecycle,
            BranchAuthorizationService authorizationService,
            IdentityNumberHasher identityNumberHasher,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readKycRequestPort = readKycRequestPort;
        this.writeKycRequestPort = writeKycRequestPort;
        this.memberResolver = memberResolver;
        this.memberLifecycle = memberLifecycle;
        this.authorizationService = authorizationService;
        this.identityNumberHasher = identityNumberHasher;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public KycRequestDetail handle(SubmitKycRequestCommand command) {
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byCode(command.memberCode());
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                memberContext.homeBranch().code(),
                SecurityPermission.MEMBER_MANAGE
        );
        if (readKycRequestPort.existsApprovedByMemberId(memberContext.member().id())) {
            throw DomainException.conflict("Member already has an approved KYC request");
        }

        String requestCode;
        try {
            requestCode = writeKycRequestPort.insert(new WriteKycRequestPort.NewKycRequest(
                    memberContext.member().id(),
                    IdentityType.CCCD,
                    mask(command.normalizedIdentityNumber()),
                    identityNumberHasher.hash(command.normalizedIdentityNumber()),
                    command.frontImageKey(),
                    command.backImageKey(),
                    KycRequestStatus.PENDING,
                    OffsetDateTime.now(clock)
            ));
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, "ux_kyc_member_pending")) {
                throw DomainException.conflict(
                        "Member already has a pending KYC request"
                );
            }
            if (SqlErrors.isUniqueViolation(exception)) {
                throw DomainException.conflict("KYC request violates a unique constraint");
            }
            throw exception;
        }

        memberLifecycle.markKycPending(memberContext.member().id());
        return toDetail(reload(requestCode), memberContext);
    }

    @Override
    @Transactional
    public KycRequestDetail handle(ApproveKycRequestCommand command) {
        return review(
                command.requestCode(),
                command.keycloakUserId(),
                KycRequestStatus.APPROVED,
                null
        );
    }

    @Override
    @Transactional
    public KycRequestDetail handle(RejectKycRequestCommand command) {
        return review(
                command.requestCode(),
                command.keycloakUserId(),
                KycRequestStatus.REJECTED,
                command.reason()
        );
    }

    @Override
    @Transactional
    public KycRequestDetail handle(RequestKycResubmissionCommand command) {
        return review(
                command.requestCode(),
                command.keycloakUserId(),
                KycRequestStatus.REQUEST_RESUBMIT,
                command.reason()
        );
    }

    private KycRequestDetail review(
            String requestCode,
            String keycloakUserId,
            KycRequestStatus targetStatus,
            String rejectionReason
    ) {
        KycRequest current = reload(requestCode);
        if (!current.status().canTransitionTo(targetStatus)) {
            throw DomainException.validation(
                    "Invalid KYC status transition: " + current.status() + " -> " + targetStatus
            );
        }

        KycMemberResolver.KycMemberContext memberContext = memberResolver.byId(current.memberId());
        StaffPrincipalRef reviewer = authorizationService.requireBranchPermission(
                keycloakUserId,
                memberContext.homeBranch().code(),
                SecurityPermission.KYC_APPROVE
        );

        OffsetDateTime reviewedAt = OffsetDateTime.now(clock);
        int updated;
        try {
            updated = writeKycRequestPort.updateReview(
                    requestCode,
                    current.status(),
                    targetStatus,
                    reviewer.id(),
                    reviewedAt,
                    rejectionReason
            );
        } catch (DataIntegrityViolationException exception) {
            if (targetStatus == KycRequestStatus.APPROVED
                    && SqlErrors.isUniqueViolation(exception)) {
                throw DomainException.conflict(
                        "This CCCD has already been approved for another member"
                );
            }
            throw exception;
        }

        if (updated == 0) {
            throw DomainException.conflict(
                    "KYC request status changed concurrently, please retry: " + requestCode
            );
        }
        if (targetStatus == KycRequestStatus.APPROVED) {
            memberLifecycle.markKycApproved(current.memberId());
        }

        auditRecorder.record(AuditRecord.staffAction(
                reviewer,
                "KYC_REQUEST_REVIEWED",
                "KYC_REQUEST",
                current.id(),
                current.requestCode(),
                memberContext.homeBranch().id(),
                new KycReviewSnapshot(current.status(), null, null, false),
                new KycReviewSnapshot(targetStatus, reviewer.employeeCode(), reviewedAt, rejectionReason != null)
        ));
        return toDetail(reload(requestCode), memberContext);
    }

    private KycRequest reload(String requestCode) {
        return readKycRequestPort.getByCode(requestCode)
                .orElseThrow(() -> DomainException.notFound("KYC request not found: " + requestCode));
    }

    private static KycRequestDetail toDetail(
            KycRequest request,
            KycMemberResolver.KycMemberContext memberContext
    ) {
        return KycRequestDetail.fromDomain(
                request,
                memberContext.member().code(),
                memberContext.homeBranch().code()
        );
    }

    private static String mask(String normalizedIdentityNumber) {
        return "********"
                + normalizedIdentityNumber.substring(normalizedIdentityNumber.length() - 4);
    }

    private record KycReviewSnapshot(
            KycRequestStatus status,
            String reviewerEmployeeCode,
            OffsetDateTime reviewedAt,
            boolean reasonProvided
    ) {
    }
}
