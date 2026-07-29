package com.gym.kyc.adapter.in.rest.admin.response;

import com.gym.kyc.application.view.TrialActivationDetail;
import com.gym.kyc.domain.TrialUsageStatus;

import java.time.OffsetDateTime;

public record TrialActivationResponse(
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
    public static TrialActivationResponse fromDomain(TrialActivationDetail trial) {
        return new TrialActivationResponse(
                trial.memberCode(),
                trial.identityNumberMasked(),
                trial.membershipCode(),
                trial.packagePlanCode(),
                trial.saleBranchCode(),
                trial.trialStartedAt(),
                trial.trialEndedAt(),
                trial.status(),
                trial.createdAt()
        );
    }
}
