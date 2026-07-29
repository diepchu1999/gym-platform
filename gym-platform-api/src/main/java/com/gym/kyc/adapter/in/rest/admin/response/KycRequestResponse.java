package com.gym.kyc.adapter.in.rest.admin.response;

import com.gym.kyc.application.view.KycRequestDetail;
import com.gym.kyc.domain.IdentityType;
import com.gym.kyc.domain.KycRequestStatus;

import java.time.OffsetDateTime;

public record KycRequestResponse(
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
    public static KycRequestResponse fromDomain(KycRequestDetail request) {
        return new KycRequestResponse(
                request.requestCode(),
                request.memberCode(),
                request.homeBranchCode(),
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
