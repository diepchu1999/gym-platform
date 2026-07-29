package com.gym.kyc.application.service;

import com.gym.kyc.application.port.in.GetStudentVerificationUseCase;
import com.gym.kyc.application.port.in.ListMemberStudentVerificationsUseCase;
import com.gym.kyc.application.port.out.ReadStudentVerificationPort;
import com.gym.kyc.application.query.GetStudentVerificationQuery;
import com.gym.kyc.application.query.ListMemberStudentVerificationsQuery;
import com.gym.kyc.application.view.StudentVerificationDetail;
import com.gym.kyc.domain.StudentVerification;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class StudentVerificationQueryService implements
        GetStudentVerificationUseCase,
        ListMemberStudentVerificationsUseCase {
    private final ReadStudentVerificationPort readStudentVerificationPort;
    private final KycMemberResolver memberResolver;
    private final BranchAuthorizationService authorizationService;

    StudentVerificationQueryService(
            ReadStudentVerificationPort readStudentVerificationPort,
            KycMemberResolver memberResolver,
            BranchAuthorizationService authorizationService
    ) {
        this.readStudentVerificationPort = readStudentVerificationPort;
        this.memberResolver = memberResolver;
        this.authorizationService = authorizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentVerificationDetail handle(GetStudentVerificationQuery query) {
        StudentVerification verification = readStudentVerificationPort
                .getByCode(query.verificationCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Student verification not found: " + query.verificationCode()
                ));
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byId(
                verification.memberId()
        );
        requireReadPermission(query.keycloakUserId(), memberContext);
        return toDetail(verification, memberContext);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentVerificationDetail> handle(ListMemberStudentVerificationsQuery query) {
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byCode(query.memberCode());
        requireReadPermission(query.keycloakUserId(), memberContext);
        return readStudentVerificationPort.listByMemberId(memberContext.member().id()).stream()
                .map(verification -> toDetail(verification, memberContext))
                .toList();
    }

    private void requireReadPermission(
            String keycloakUserId,
            KycMemberResolver.KycMemberContext memberContext
    ) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                memberContext.homeBranch().code(),
                SecurityPermission.KYC_APPROVE
        );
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
}
