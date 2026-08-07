package com.gym.pt.application.view;

import com.gym.pt.domain.TrainerTierStatus;

import java.time.OffsetDateTime;

public record TrainerTierDetail(
        String code,
        String name,
        String description,
        TrainerTierStatus status,
        int sortOrder,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
