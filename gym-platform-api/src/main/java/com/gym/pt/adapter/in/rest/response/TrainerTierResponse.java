package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.TrainerTierDetail;

import java.time.OffsetDateTime;

public record TrainerTierResponse(
        String code,
        String name,
        String description,
        String status,
        int sortOrder,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static TrainerTierResponse fromDomain(TrainerTierDetail detail) {
        return new TrainerTierResponse(
                detail.code(),
                detail.name(),
                detail.description(),
                detail.status().name(),
                detail.sortOrder(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
