package com.gym.payment.adapter.in.rest.admin.response;

import com.gym.payment.application.view.PaymentListItem;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentListItemResponse(
        String paymentCode,
        String orderCode,
        String orderType,
        String branchCode,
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
        OffsetDateTime createdAt
) {
    public static PaymentListItemResponse fromDomain(PaymentListItem item) {
        return new PaymentListItemResponse(
                item.paymentCode(),
                item.orderCode(),
                item.orderType(),
                item.branchCode(),
                item.contractCode(),
                item.classPassCode(),
                item.ptSessionPassCode(),
                item.paymentMethod(),
                item.paymentStatus(),
                item.provider(),
                item.providerTransactionId(),
                item.amount(),
                item.currency(),
                item.paidAt(),
                item.createdAt()
        );
    }
}
