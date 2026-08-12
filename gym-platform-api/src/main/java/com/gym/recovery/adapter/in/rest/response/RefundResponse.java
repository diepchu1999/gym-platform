package com.gym.recovery.adapter.in.rest.response;

import com.gym.recovery.application.view.RefundView;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record RefundResponse(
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
    public static RefundResponse fromDomain(RefundView view) {
        return new RefundResponse(
                view.refundCode(),
                view.orderCode(),
                view.branchCode(),
                view.sourceInterruptionCode(),
                view.amount(),
                view.currency(),
                view.reason(),
                view.status(),
                view.completionNote(),
                view.refundedAt(),
                view.createdAt()
        );
    }
}
