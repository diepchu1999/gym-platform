package com.gym.kyc.domain;

public enum StudentVerificationStatus {
    PENDING,
    APPROVED,
    REJECTED,
    EXPIRED;

    public boolean canTransitionTo(StudentVerificationStatus target) {
        return switch (this) {
            case PENDING -> target == APPROVED || target == REJECTED;
            case APPROVED -> target == EXPIRED;
            case REJECTED, EXPIRED -> false;
        };
    }
}
