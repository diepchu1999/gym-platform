package com.gym.finance.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

public record InstallmentApplication(
        long id,
        String code,
        long orderId,
        String provider,
        InstallmentStatus status,
        String providerApplicationCode,
        BigDecimal amount,
        OffsetDateTime submittedAt,
        OffsetDateTime approvedAt,
        String rejectedReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public InstallmentApplication {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
