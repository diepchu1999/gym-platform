package com.gym.kyc.application.port.out;

import com.gym.kyc.domain.StudentVerification;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadStudentVerificationPort {
    Optional<StudentVerification> getByCode(String verificationCode);

    List<StudentVerification> listByMemberId(long memberId);

    boolean existsApprovedAt(long memberId, OffsetDateTime at);
}
