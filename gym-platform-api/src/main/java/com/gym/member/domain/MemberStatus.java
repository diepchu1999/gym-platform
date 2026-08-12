package com.gym.member.domain;

public enum MemberStatus {
    LEAD,
    REGISTERED,
    KYC_PENDING,
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    BLACKLISTED;

    public boolean canTransitionTo(MemberStatus target) {
        return switch (this) {
            case LEAD -> target == REGISTERED;
            case REGISTERED -> target == KYC_PENDING;
            case KYC_PENDING -> target == ACTIVE;
            case ACTIVE -> target == INACTIVE || target == SUSPENDED || target == BLACKLISTED;
            case INACTIVE, SUSPENDED, BLACKLISTED -> false;
        };
    }

    public boolean canBeRestoredToActive() {
        return this == INACTIVE || this == SUSPENDED;
    }
}
