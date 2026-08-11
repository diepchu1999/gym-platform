package com.gym.payment.adapter.in.rest.admin.response;

import com.gym.payment.application.view.OrderDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderDetailResponse(
        String orderCode,
        String memberCode,
        String memberName,
        String branchCode,
        String branchName,
        String orderType,
        String contractCode,
        String couponCode,
        String status,
        BigDecimal subtotalAmount,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        String currency,
        List<OrderItemDetailResponse> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static OrderDetailResponse fromDomain(OrderDetail detail) {
        return new OrderDetailResponse(
                detail.orderCode(),
                detail.memberCode(),
                detail.memberName(),
                detail.branchCode(),
                detail.branchName(),
                detail.orderType(),
                detail.contractCode(),
                detail.couponCode(),
                detail.status(),
                detail.subtotalAmount(),
                detail.discountAmount(),
                detail.totalAmount(),
                detail.currency(),
                detail.items().stream()
                        .map(OrderItemDetailResponse::fromDomain)
                        .toList(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }
}
