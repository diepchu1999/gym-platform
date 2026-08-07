package com.gym.pt.application.view;

import java.time.OffsetDateTime;

public record PackagePlanTierDetail(
        String packagePlanCode,
        String packagePlanName,
        String trainerTierCode,
        String trainerTierName,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
