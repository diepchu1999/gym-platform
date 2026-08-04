package com.gym.contract.adapter.in.rest.admin.response;

import com.gym.contract.application.view.ContractDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ContractDetailResponse(
        String contractCode,
        String memberCode,
        String memberName,
        String packagePlanCode,
        String packagePlanName,
        String packageType,
        String saleBranchCode,
        String saleBranchName,
        String status,
        OffsetDateTime signedAt,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        BigDecimal totalAmount,
        String currency,
        String documentUrl,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ContractDetailResponse fromDomain(ContractDetail detail) {
        return new ContractDetailResponse(
                detail.contractCode(),
                detail.memberCode(),
                detail.memberName(),
                detail.packagePlanCode(),
                detail.packagePlanName(),
                detail.packageType(),
                detail.saleBranchCode(),
                detail.saleBranchName(),
                detail.status().name(),
                detail.signedAt(),
                detail.effectiveFrom(),
                detail.effectiveTo(),
                detail.totalAmount(),
                detail.currency(),
                detail.documentUrl(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
