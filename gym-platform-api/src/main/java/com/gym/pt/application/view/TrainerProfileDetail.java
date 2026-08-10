package com.gym.pt.application.view;

import com.gym.pt.domain.TrainerProfileStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TrainerProfileDetail(
        String code,
        String employeeCode,
        String fullName,
        String branchCode,
        String branchName,
        String trainerTierCode,
        String trainerTierName,
        String specialties,
        BigDecimal pricePerSession,
        String currency,
        TrainerProfileStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
