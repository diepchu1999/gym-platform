package com.gym.payment.adapter.in.rest.admin.response;

import com.gym.payment.application.view.PaymentDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentDetailResponse(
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
    public static PaymentDetailResponse fromDomain(PaymentDetail detail) {
        return new PaymentDetailResponse(
                detail.paymentCode(),
                detail.orderCode(),
                detail.branchCode(),
                detail.branchName(),
                detail.contractCode(),
                detail.classPassCode(),
                detail.ptSessionPassCode(),
                detail.paymentMethod(),
                detail.paymentStatus(),
                detail.provider(),
                detail.providerTransactionId(),
                detail.amount(),
                detail.currency(),
                detail.paidAt(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
