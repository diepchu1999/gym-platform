package com.gym.kyc.application.view;

import com.gym.kyc.domain.IdentityType;
import com.gym.kyc.domain.KycRequest;
import com.gym.kyc.domain.KycRequestStatus;

import java.time.OffsetDateTime;

public record KycRequestDetail(
        String requestCode,
        String memberCode,
        String homeBranchCode,
        IdentityType identityType,
        String identityNumberMasked,
        String frontImageKey,
        String backImageKey,
        KycRequestStatus status,
        OffsetDateTime submittedAt,
        OffsetDateTime reviewedAt,
        String rejectionReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static KycRequestDetail fromDomain(
            KycRequest request,
            String memberCode,
            String homeBranchCode
    ) {
        return new KycRequestDetail(
                request.requestCode(),
                memberCode,
                homeBranchCode,
                request.identityType(),
                request.identityNumberMasked(),
                request.frontImageKey(),
                request.backImageKey(),
                request.status(),
                request.submittedAt(),
                request.reviewedAt(),
                request.rejectionReason(),
                request.createdAt(),
                request.updatedAt()
        );
    }
}
