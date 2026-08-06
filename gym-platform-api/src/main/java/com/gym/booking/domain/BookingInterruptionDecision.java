package com.gym.booking.domain;

import java.util.Objects;

public record BookingInterruptionDecision(
        BookingInterruptionResolution resolution,
        BookingInterruptionApprovalStatus approvalStatus,
        RestorationEligibility restoration
) {
    public BookingInterruptionDecision {
        Objects.requireNonNull(resolution, "resolution");
        Objects.requireNonNull(approvalStatus, "approvalStatus");
        Objects.requireNonNull(restoration, "restoration");
    }
}
