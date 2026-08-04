package com.gym.contract.application.view;

import com.gym.contract.domain.ContractStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ContractDetail(
        String contractCode,
        String memberCode,
        String memberName,
        String packagePlanCode,
        String packagePlanName,
        String packageType,
        String saleBranchCode,
        String saleBranchName,
        ContractStatus status,
        OffsetDateTime signedAt,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        BigDecimal totalAmount,
        String currency,
        String documentUrl,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
