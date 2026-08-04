package com.gym.contract.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

public final class Contract {
    private final long id;
    private final String code;
    private final long memberId;
    private final long packagePlanId;
    private final long saleBranchId;
    private final ContractStatus status;
    private final OffsetDateTime signedAt;
    private final OffsetDateTime effectiveFrom;
    private final OffsetDateTime effectiveTo;
    private final BigDecimal totalAmount;
    private final String currency;
    private final String documentUrl;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private Contract(
            long id,
            String code,
            long memberId,
            long packagePlanId,
            long saleBranchId,
            ContractStatus status,
            OffsetDateTime signedAt,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo,
            BigDecimal totalAmount,
            String currency,
            String documentUrl,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code");
        this.memberId = memberId;
        this.packagePlanId = packagePlanId;
        this.saleBranchId = saleBranchId;
        this.status = Objects.requireNonNull(status, "status");
        this.signedAt = signedAt;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.totalAmount = Objects.requireNonNull(totalAmount, "totalAmount");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.documentUrl = documentUrl;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static Contract of(
            long id,
            String code,
            long memberId,
            long packagePlanId,
            long saleBranchId,
            ContractStatus status,
            OffsetDateTime signedAt,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo,
            BigDecimal totalAmount,
            String currency,
            String documentUrl,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        return new Contract(
                id,
                code,
                memberId,
                packagePlanId,
                saleBranchId,
                status,
                signedAt,
                effectiveFrom,
                effectiveTo,
                totalAmount,
                currency,
                documentUrl,
                createdAt,
                updatedAt
        );
    }

    public long id() {
        return id;
    }

    public String code() {
        return code;
    }

    public long memberId() {
        return memberId;
    }

    public long packagePlanId() {
        return packagePlanId;
    }

    public long saleBranchId() {
        return saleBranchId;
    }

    public ContractStatus status() {
        return status;
    }

    public OffsetDateTime signedAt() {
        return signedAt;
    }

    public OffsetDateTime effectiveFrom() {
        return effectiveFrom;
    }

    public OffsetDateTime effectiveTo() {
        return effectiveTo;
    }

    public BigDecimal totalAmount() {
        return totalAmount;
    }

    public String currency() {
        return currency;
    }

    public String documentUrl() {
        return documentUrl;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }

    public OffsetDateTime updatedAt() {
        return updatedAt;
    }
}
