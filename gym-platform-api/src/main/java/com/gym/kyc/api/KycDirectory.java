package com.gym.kyc.api;

import java.time.OffsetDateTime;

public interface KycDirectory {
    boolean isKycApproved(long memberId);

    boolean isStudentVerificationApproved(long memberId, OffsetDateTime at);
}
