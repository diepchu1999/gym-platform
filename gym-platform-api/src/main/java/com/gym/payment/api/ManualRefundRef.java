package com.gym.payment.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ManualRefundRef(
        long id,
        String refundCode,
        long orderId,
        String orderCode,
        long branchId,
        String sourceInterruptionCode,
        BigDecimal amount,
        String currency,
        String reason,
        String status,
        long approvedByStaffId,
        Long completedByStaffId,
        String completionNote,
        OffsetDateTime refundedAt,
        OffsetDateTime createdAt
) {
}
