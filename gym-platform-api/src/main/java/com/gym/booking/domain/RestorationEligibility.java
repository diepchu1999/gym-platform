package com.gym.booking.domain;

public record RestorationEligibility(
        boolean restorationEligible,
        boolean refundEligible,
        boolean quotaRestorationEligible
) {
}
