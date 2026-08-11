package com.gym.payment.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderDetail(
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
        List<OrderItemDetail> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
