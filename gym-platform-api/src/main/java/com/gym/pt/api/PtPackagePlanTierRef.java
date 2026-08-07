package com.gym.pt.api;

public record PtPackagePlanTierRef(
        long packagePlanId,
        long trainerTierId,
        String trainerTierCode,
        String trainerTierName
) {
}
