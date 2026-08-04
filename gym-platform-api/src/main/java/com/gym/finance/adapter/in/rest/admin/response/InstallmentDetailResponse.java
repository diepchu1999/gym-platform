package com.gym.finance.adapter.in.rest.admin.response;

import com.gym.finance.application.view.InstallmentDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InstallmentDetailResponse(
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
    public static InstallmentDetailResponse fromDomain(InstallmentDetail detail) {
        return new InstallmentDetailResponse(
                detail.applicationCode(),
                detail.orderCode(),
                detail.branchCode(),
                detail.branchName(),
                detail.provider(),
                detail.status(),
                detail.providerApplicationCode(),
                detail.amount(),
                detail.currency(),
                detail.paymentCode(),
                detail.submittedAt(),
                detail.approvedAt(),
                detail.rejectedReason(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
