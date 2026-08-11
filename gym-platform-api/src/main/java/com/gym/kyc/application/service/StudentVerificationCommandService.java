package com.gym.kyc.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.kyc.application.command.ApproveStudentVerificationCommand;
import com.gym.kyc.application.command.RejectStudentVerificationCommand;
import com.gym.kyc.application.command.SubmitStudentVerificationCommand;
import com.gym.kyc.application.port.in.ApproveStudentVerificationUseCase;
import com.gym.kyc.application.port.in.RejectStudentVerificationUseCase;
import com.gym.kyc.application.port.in.SubmitStudentVerificationUseCase;
import com.gym.kyc.application.port.out.ReadStudentVerificationPort;
import com.gym.kyc.application.port.out.WriteStudentVerificationPort;
import com.gym.kyc.application.view.StudentVerificationDetail;
import com.gym.kyc.domain.StudentVerification;
import com.gym.kyc.domain.StudentVerificationStatus;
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
class StudentVerificationCommandService implements
        SubmitStudentVerificationUseCase,
        ApproveStudentVerificationUseCase,
        RejectStudentVerificationUseCase {
    private final ReadStudentVerificationPort readStudentVerificationPort;
    private final WriteStudentVerificationPort writeStudentVerificationPort;
    private final KycMemberResolver memberResolver;
    private final MemberLifecycle memberLifecycle;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    StudentVerificationCommandService(
            ReadStudentVerificationPort readStudentVerificationPort,
            WriteStudentVerificationPort writeStudentVerificationPort,
            KycMemberResolver memberResolver,
            MemberLifecycle memberLifecycle,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readStudentVerificationPort = readStudentVerificationPort;
        this.writeStudentVerificationPort = writeStudentVerificationPort;
        this.memberResolver = memberResolver;
        this.memberLifecycle = memberLifecycle;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public StudentVerificationDetail handle(SubmitStudentVerificationCommand command) {
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byCode(command.memberCode());
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                memberContext.homeBranch().code(),
                SecurityPermission.MEMBER_MANAGE
        );

        String verificationCode;
        try {
            verificationCode = writeStudentVerificationPort.insert(
                    new WriteStudentVerificationPort.NewStudentVerification(
                            memberContext.member().id(),
                            command.schoolName(),
                            command.studentCardImageKey(),
                            StudentVerificationStatus.PENDING
                    )
            );
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, "ux_student_member_pending")) {
                throw DomainException.conflict(
                        "Member already has a pending student verification"
                );
            }
            throw exception;
        }
        return toDetail(reload(verificationCode), memberContext);
    }

    @Override
    @Transactional
    public StudentVerificationDetail handle(ApproveStudentVerificationCommand command) {
        StudentVerification current = reload(command.verificationCode());
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byId(current.memberId());
        StaffPrincipalRef reviewer = requireReviewPermission(command.keycloakUserId(), memberContext);
        requireTransition(current, StudentVerificationStatus.APPROVED);

        OffsetDateTime reviewedAt = OffsetDateTime.now(clock);
        OffsetDateTime expiredAt = command.expiredAt() == null
                ? reviewedAt.plusYears(1)
                : command.expiredAt();
        if (!expiredAt.isAfter(reviewedAt)) {
            throw DomainException.validation("expiredAt must be after the review time");
        }

        updateReview(
                current,
                StudentVerificationStatus.APPROVED,
                reviewer,
                reviewedAt,
                expiredAt,
                memberContext.homeBranch().id()
        );
        memberLifecycle.markStudentVerified(current.memberId());
        return toDetail(reload(current.verificationCode()), memberContext);
    }

    @Override
    @Transactional
    public StudentVerificationDetail handle(RejectStudentVerificationCommand command) {
        StudentVerification current = reload(command.verificationCode());
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byId(current.memberId());
        StaffPrincipalRef reviewer = requireReviewPermission(command.keycloakUserId(), memberContext);
        requireTransition(current, StudentVerificationStatus.REJECTED);

        updateReview(
                current,
                StudentVerificationStatus.REJECTED,
                reviewer,
                OffsetDateTime.now(clock),
                null,
                memberContext.homeBranch().id()
        );
        return toDetail(reload(current.verificationCode()), memberContext);
    }

    private StaffPrincipalRef requireReviewPermission(
            String keycloakUserId,
            KycMemberResolver.KycMemberContext memberContext
    ) {
        return authorizationService.requireBranchPermission(
                keycloakUserId,
                memberContext.homeBranch().code(),
                SecurityPermission.KYC_APPROVE
        );
    }

    private void updateReview(
            StudentVerification current,
            StudentVerificationStatus targetStatus,
            StaffPrincipalRef reviewer,
            OffsetDateTime reviewedAt,
            OffsetDateTime expiredAt,
            long branchId
    ) {
        int updated = writeStudentVerificationPort.updateReview(
                current.verificationCode(),
                current.status(),
                targetStatus,
                reviewer.id(),
                reviewedAt,
                expiredAt
        );
        if (updated == 0) {
            throw DomainException.conflict(
                    "Student verification status changed concurrently, please retry: "
                            + current.verificationCode()
            );
        }
        auditRecorder.record(AuditRecord.staffAction(
                reviewer,
                "STUDENT_VERIFICATION_REVIEWED",
                "STUDENT_VERIFICATION",
                current.id(),
                current.verificationCode(),
                branchId,
                new StudentReviewSnapshot(current.status(), current.expiredAt(), null, null),
                new StudentReviewSnapshot(
                        targetStatus,
                        expiredAt,
                        reviewer.employeeCode(),
                        reviewedAt
                )
        ));
    }

    private StudentVerification reload(String verificationCode) {
        return readStudentVerificationPort.getByCode(verificationCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Student verification not found: " + verificationCode
                ));
    }

    private static void requireTransition(
            StudentVerification current,
            StudentVerificationStatus targetStatus
    ) {
        if (!current.status().canTransitionTo(targetStatus)) {
            throw DomainException.validation(
                    "Invalid student verification status transition: "
                            + current.status() + " -> " + targetStatus
            );
        }
    }

    private static StudentVerificationDetail toDetail(
            StudentVerification verification,
            KycMemberResolver.KycMemberContext memberContext
    ) {
        return StudentVerificationDetail.fromDomain(
                verification,
                memberContext.member().code(),
                memberContext.homeBranch().code()
        );
    }

    private record StudentReviewSnapshot(
            StudentVerificationStatus status,
            OffsetDateTime expiredAt,
            String reviewerEmployeeCode,
            OffsetDateTime reviewedAt
    ) {
    }
}
