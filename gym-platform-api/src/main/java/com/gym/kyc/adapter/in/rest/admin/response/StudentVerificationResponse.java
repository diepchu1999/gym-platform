package com.gym.kyc.adapter.in.rest.admin.response;

import com.gym.kyc.application.view.StudentVerificationDetail;
import com.gym.kyc.domain.StudentVerificationStatus;

import java.time.OffsetDateTime;

public record StudentVerificationResponse(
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
    public static StudentVerificationResponse fromDomain(StudentVerificationDetail verification) {
        return new StudentVerificationResponse(
                verification.verificationCode(),
                verification.memberCode(),
                verification.homeBranchCode(),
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
