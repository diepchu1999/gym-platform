package com.gym.member.application.view;

public record MemberAccountProvisioningResult(
        String memberCode,
        Outcome outcome,
        SetupEmailStatus setupEmailStatus
) {
    public enum Outcome {
        PROVISIONED,
        REINVITED
    }

    public enum SetupEmailStatus {
        REQUESTED,
        RETRY_REQUIRED
    }
}
