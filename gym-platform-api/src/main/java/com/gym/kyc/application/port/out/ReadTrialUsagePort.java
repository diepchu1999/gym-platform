package com.gym.kyc.application.port.out;

import com.gym.kyc.domain.TrialUsage;

import java.util.Optional;

public interface ReadTrialUsagePort {
    Optional<TrialUsage> findByMemberId(long memberId);
}
