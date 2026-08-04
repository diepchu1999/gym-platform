package com.gym.contract.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ContractRef(
        long id,
        String code,
        long memberId,
        long packagePlanId,
        long saleBranchId,
        String status,
        OffsetDateTime signedAt,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        BigDecimal totalAmount,
        String currency
) {
}
