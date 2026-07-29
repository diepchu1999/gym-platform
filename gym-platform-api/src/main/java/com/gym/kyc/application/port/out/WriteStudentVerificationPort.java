package com.gym.kyc.application.port.out;

import com.gym.kyc.domain.StudentVerificationStatus;

import java.time.OffsetDateTime;

public interface WriteStudentVerificationPort {
    String insert(NewStudentVerification verification);

    int updateReview(
            String verificationCode,
            StudentVerificationStatus expectedStatus,
            StudentVerificationStatus targetStatus,
            long reviewedBy,
            OffsetDateTime reviewedAt,
            OffsetDateTime expiredAt
    );

    record NewStudentVerification(
            long memberId,
            String schoolName,
            String studentCardImageKey,
            StudentVerificationStatus status
    ) {
    }
}
