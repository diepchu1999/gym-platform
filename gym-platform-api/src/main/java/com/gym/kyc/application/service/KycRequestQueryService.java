package com.gym.kyc.application.service;

import com.gym.kyc.api.KycDirectory;
import com.gym.kyc.application.port.in.GetKycRequestUseCase;
import com.gym.kyc.application.port.in.ListMemberKycRequestsUseCase;
import com.gym.kyc.application.port.out.ReadKycRequestPort;
import com.gym.kyc.application.port.out.ReadStudentVerificationPort;
import com.gym.kyc.application.port.out.ReadTrialUsagePort;
import com.gym.kyc.application.query.GetKycRequestQuery;
import com.gym.kyc.application.query.ListMemberKycRequestsQuery;
import com.gym.kyc.application.view.KycRequestDetail;
import com.gym.kyc.domain.KycRequest;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
class KycRequestQueryService implements
        GetKycRequestUseCase,
        ListMemberKycRequestsUseCase,
        KycDirectory {
    private final ReadKycRequestPort readKycRequestPort;
    private final ReadStudentVerificationPort readStudentVerificationPort;
    private final ReadTrialUsagePort readTrialUsagePort;
    private final KycMemberResolver memberResolver;
    private final BranchAuthorizationService authorizationService;

    KycRequestQueryService(
            ReadKycRequestPort readKycRequestPort,
            ReadStudentVerificationPort readStudentVerificationPort,
            ReadTrialUsagePort readTrialUsagePort,
            KycMemberResolver memberResolver,
            BranchAuthorizationService authorizationService
    ) {
        this.readKycRequestPort = readKycRequestPort;
        this.readStudentVerificationPort = readStudentVerificationPort;
        this.readTrialUsagePort = readTrialUsagePort;
        this.memberResolver = memberResolver;
        this.authorizationService = authorizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public KycRequestDetail handle(GetKycRequestQuery query) {
        KycRequest request = readKycRequestPort.getByCode(query.requestCode())
                .orElseThrow(() -> DomainException.notFound(
                        "KYC request not found: " + query.requestCode()
                ));
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byId(request.memberId());
        requireReadPermission(query.keycloakUserId(), memberContext);
        return toDetail(request, memberContext);
    }

    @Override
    @Transactional(readOnly = true)
    public List<KycRequestDetail> handle(ListMemberKycRequestsQuery query) {
        KycMemberResolver.KycMemberContext memberContext = memberResolver.byCode(query.memberCode());
        requireReadPermission(query.keycloakUserId(), memberContext);
        return readKycRequestPort.listByMemberId(memberContext.member().id()).stream()
                .map(request -> toDetail(request, memberContext))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isKycApproved(long memberId) {
        return readKycRequestPort.existsApprovedByMemberId(memberId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isStudentVerificationApproved(long memberId, OffsetDateTime at) {
        return readStudentVerificationPort.existsApprovedAt(memberId, at);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isTrialActive(long memberId, OffsetDateTime at) {
        return readTrialUsagePort.existsActiveAt(memberId, at);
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
}
