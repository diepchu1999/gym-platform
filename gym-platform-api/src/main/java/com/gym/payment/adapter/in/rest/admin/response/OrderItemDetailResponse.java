package com.gym.payment.adapter.in.rest.admin.response;

import com.gym.payment.application.view.OrderItemDetail;

import java.math.BigDecimal;

public record OrderItemDetailResponse(
        String itemType,
        String referenceCode,
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineAmount
) {
    public static OrderItemDetailResponse fromDomain(OrderItemDetail detail) {
        return new OrderItemDetailResponse(
                detail.itemType(),
                detail.referenceCode(),
                detail.description(),
                detail.quantity(),
                detail.unitPrice(),
                detail.lineAmount()
        );
    }
}
