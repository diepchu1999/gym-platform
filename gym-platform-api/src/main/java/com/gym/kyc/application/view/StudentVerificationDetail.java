package com.gym.kyc.application.view;

import com.gym.kyc.domain.StudentVerification;
import com.gym.kyc.domain.StudentVerificationStatus;

import java.time.OffsetDateTime;

public record StudentVerificationDetail(
        String verificationCode,
        String memberCode,
        String homeBranchCode,
        String schoolName,
        String studentCardImageKey,
        StudentVerificationStatus status,
        OffsetDateTime expiredAt,
        OffsetDateTime reviewedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static StudentVerificationDetail fromDomain(
            StudentVerification verification,
            String memberCode,
            String homeBranchCode
    ) {
        return new StudentVerificationDetail(
                verification.verificationCode(),
                memberCode,
                homeBranchCode,
                verification.schoolName(),
                verification.studentCardImageKey(),
                verification.status(),
                verification.expiredAt(),
                verification.reviewedAt(),
                verification.createdAt(),
                verification.updatedAt()
        );
    }
}
