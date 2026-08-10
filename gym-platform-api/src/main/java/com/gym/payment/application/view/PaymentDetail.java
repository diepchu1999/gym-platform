package com.gym.payment.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentDetail(
        String paymentCode,
        String orderCode,
        String branchCode,
        String branchName,
        String contractCode,
        String classPassCode,
        String ptSessionPassCode,
        String paymentMethod,
        String paymentStatus,
        String provider,
        String providerTransactionId,
        BigDecimal amount,
        String currency,
        OffsetDateTime paidAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
