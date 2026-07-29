package com.gym.kyc.domain;

public enum KycRequestStatus {
    NOT_SUBMITTED,
    PENDING,
    APPROVED,
    REJECTED,
    REQUEST_RESUBMIT,
    EXPIRED;

    public boolean canTransitionTo(KycRequestStatus target) {
        return switch (this) {
            case NOT_SUBMITTED -> target == PENDING;
            case PENDING -> target == APPROVED
                    || target == REJECTED
                    || target == REQUEST_RESUBMIT;
            case APPROVED -> target == EXPIRED;
            case REJECTED, REQUEST_RESUBMIT, EXPIRED -> false;
        };
    }
}
