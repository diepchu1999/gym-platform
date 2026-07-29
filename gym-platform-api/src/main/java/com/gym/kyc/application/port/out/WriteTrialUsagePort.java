package com.gym.kyc.application.port.out;

import com.gym.kyc.domain.TrialUsageStatus;

import java.time.OffsetDateTime;

public interface WriteTrialUsagePort {
    long insert(NewTrialUsage trialUsage);

    record NewTrialUsage(
            long memberId,
            String identityNumberHash,
            OffsetDateTime trialStartedAt,
            OffsetDateTime trialEndedAt,
            TrialUsageStatus status
    ) {
    }
}
