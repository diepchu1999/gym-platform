package com.gym.membership.domain;

public enum MembershipStatus {
    PENDING_PAYMENT,
    ACTIVE,
    EXPIRED,
    SUSPENDED,
    CANCELLED;

    /**
     * Defines transitions available to the admin status API. Internal activation
     * from {@code PENDING_PAYMENT} to {@code ACTIVE} is performed exclusively by
     * {@code MembershipProvisioning} through guarded SQL and intentionally does
     * not use this policy. See
     * {@code gym-platform-docs/vi/business/status-flow.md}.
     */
    public boolean canBeManuallyTransitionedTo(MembershipStatus target) {
        return switch (this) {
            case ACTIVE -> target == SUSPENDED || target == CANCELLED;
            case PENDING_PAYMENT, EXPIRED, SUSPENDED, CANCELLED -> false;
        };
    }
}
