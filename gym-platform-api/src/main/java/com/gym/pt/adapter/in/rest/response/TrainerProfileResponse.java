package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.TrainerProfileDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TrainerProfileResponse(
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
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static TrainerProfileResponse fromDomain(TrainerProfileDetail detail) {
        return new TrainerProfileResponse(
                detail.code(),
                detail.employeeCode(),
                detail.fullName(),
                detail.branchCode(),
                detail.branchName(),
                detail.trainerTierCode(),
                detail.trainerTierName(),
                detail.specialties(),
                detail.pricePerSession(),
                detail.currency(),
                detail.status().name(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
