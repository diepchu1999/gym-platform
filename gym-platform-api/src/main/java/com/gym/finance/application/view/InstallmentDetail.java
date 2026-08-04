package com.gym.finance.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InstallmentDetail(
        String applicationCode,
        String orderCode,
        String branchCode,
        String branchName,
        String provider,
        String status,
        String providerApplicationCode,
        BigDecimal amount,
        String currency,
        String paymentCode,
        OffsetDateTime submittedAt,
        OffsetDateTime approvedAt,
        String rejectedReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
