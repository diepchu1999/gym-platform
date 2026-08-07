package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.PackagePlanTierDetail;

import java.time.OffsetDateTime;

public record PackagePlanTierResponse(
        String packagePlanCode,
        String packagePlanName,
        String trainerTierCode,
        String trainerTierName,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static PackagePlanTierResponse fromDomain(PackagePlanTierDetail detail) {
        return new PackagePlanTierResponse(
                detail.packagePlanCode(),
                detail.packagePlanName(),
                detail.trainerTierCode(),
                detail.trainerTierName(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
