package com.gym.kyc.application.port.out;

import com.gym.kyc.domain.IdentityType;
import com.gym.kyc.domain.KycRequestStatus;

import java.time.OffsetDateTime;

public interface WriteKycRequestPort {
    String insert(NewKycRequest request);

    int updateReview(
            String requestCode,
            KycRequestStatus expectedStatus,
            KycRequestStatus targetStatus,
            long reviewedBy,
            OffsetDateTime reviewedAt,
            String rejectionReason
    );

    record NewKycRequest(
            long memberId,
            IdentityType identityType,
            String identityNumberMasked,
            String identityNumberHash,
            String frontImageKey,
            String backImageKey,
            KycRequestStatus status,
            OffsetDateTime submittedAt
    ) {
    }
}
