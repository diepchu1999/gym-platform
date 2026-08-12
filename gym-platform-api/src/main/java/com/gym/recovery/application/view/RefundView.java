package com.gym.recovery.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record RefundView(
        String refundCode,
        String orderCode,
        String branchCode,
        String sourceInterruptionCode,
        BigDecimal amount,
        String currency,
        String reason,
        String status,
        String completionNote,
        OffsetDateTime refundedAt,
        OffsetDateTime createdAt
) {
}
