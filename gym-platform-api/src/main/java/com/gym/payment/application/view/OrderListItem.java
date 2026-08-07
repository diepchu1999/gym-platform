package com.gym.payment.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderListItem(
        String orderCode,
        String orderType,
        String memberCode,
        String memberName,
        String branchCode,
        String branchName,
        String packagePlanCode,
        String packagePlanName,
        String privateRoomBookingCode,
        String contractCode,
        String status,
        BigDecimal totalAmount,
        String currency,
        OffsetDateTime createdAt
) {
}
