package com.gym.kyc.application.view;

import com.gym.kyc.domain.TrialUsage;
import com.gym.kyc.domain.TrialUsageStatus;
import com.gym.membership.api.TrialMembershipRef;

import java.time.OffsetDateTime;

public record TrialActivationDetail(
        String memberCode,
        String identityNumberMasked,
        String membershipCode,
        String packagePlanCode,
        String saleBranchCode,
        OffsetDateTime trialStartedAt,
        OffsetDateTime trialEndedAt,
        TrialUsageStatus status,
        OffsetDateTime createdAt
) {
    public static TrialActivationDetail fromDomain(
            TrialUsage trialUsage,
            String memberCode,
            String identityNumberMasked,
            TrialMembershipRef membership
    ) {
        return new TrialActivationDetail(
                memberCode,
                identityNumberMasked,
                membership.membershipCode(),
                membership.packagePlanCode(),
                membership.saleBranchCode(),
                trialUsage.trialStartedAt(),
                trialUsage.trialEndedAt(),
                trialUsage.status(),
                trialUsage.createdAt()
        );
    }
}
