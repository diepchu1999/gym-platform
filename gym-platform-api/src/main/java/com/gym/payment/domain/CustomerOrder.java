package com.gym.payment.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

public final class CustomerOrder {
    private final long id;
    private final String code;
    private final Long memberId;
    private final long branchId;
    private final OrderType orderType;
    private final Long contractId;
    private final Long couponId;
    private final OrderStatus status;
    private final BigDecimal subtotalAmount;
    private final BigDecimal discountAmount;
    private final BigDecimal totalAmount;
    private final String currency;
    private final String idempotencyKey;
    private final String requestFingerprint;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    private CustomerOrder(
            long id,
            String code,
            Long memberId,
            long branchId,
            OrderType orderType,
            Long contractId,
            Long couponId,
            OrderStatus status,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String currency,
            String idempotencyKey,
            String requestFingerprint,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code");
        this.memberId = memberId;
        this.branchId = branchId;
        this.orderType = Objects.requireNonNull(orderType, "orderType");
        this.contractId = contractId;
        this.couponId = couponId;
        this.status = Objects.requireNonNull(status, "status");
        this.subtotalAmount = Objects.requireNonNull(subtotalAmount, "subtotalAmount");
        this.discountAmount = Objects.requireNonNull(discountAmount, "discountAmount");
        this.totalAmount = Objects.requireNonNull(totalAmount, "totalAmount");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.idempotencyKey = idempotencyKey;
        this.requestFingerprint = requestFingerprint;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static CustomerOrder of(
            long id,
            String code,
            Long memberId,
            long branchId,
            OrderType orderType,
            Long contractId,
            Long couponId,
            OrderStatus status,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String currency,
            String idempotencyKey,
            String requestFingerprint,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        return new CustomerOrder(
                id,
                code,
                memberId,
                branchId,
                orderType,
                contractId,
                couponId,
                status,
                subtotalAmount,
                discountAmount,
                totalAmount,
                currency,
                idempotencyKey,
                requestFingerprint,
                createdAt,
                updatedAt
        );
    }

    public static CustomerOrder of(
            long id,
            String code,
            Long memberId,
            long branchId,
            OrderType orderType,
            Long contractId,
            Long couponId,
            OrderStatus status,
            BigDecimal totalAmount,
            String currency,
            String idempotencyKey,
            String requestFingerprint,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        return of(
                id, code, memberId, branchId, orderType, contractId, couponId, status,
                totalAmount, BigDecimal.ZERO.setScale(totalAmount.scale()), totalAmount,
                currency, idempotencyKey, requestFingerprint, createdAt, updatedAt
        );
    }

    public long id() {
        return id;
    }

    public String code() {
        return code;
    }

    public Long memberId() {
        return memberId;
    }

    public long branchId() {
        return branchId;
    }

    public OrderType orderType() {
        return orderType;
    }

    public Long contractId() {
        return contractId;
    }

    public Long couponId() {
        return couponId;
    }

    public OrderStatus status() {
        return status;
    }

    public BigDecimal subtotalAmount() {
        return subtotalAmount;
    }

    public BigDecimal discountAmount() {
        return discountAmount;
    }

    public BigDecimal totalAmount() {
        return totalAmount;
    }

    public String currency() {
        return currency;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public String requestFingerprint() {
        return requestFingerprint;
    }

    public OffsetDateTime createdAt() {
        return createdAt;
    }

    public OffsetDateTime updatedAt() {
        return updatedAt;
    }
}
