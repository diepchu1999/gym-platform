package com.gym.payment.adapter.in.rest.admin.response;

import com.gym.payment.application.view.OrderListItem;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderListItemResponse(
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
    public static OrderListItemResponse fromDomain(OrderListItem item) {
        return new OrderListItemResponse(
                item.orderCode(),
                item.orderType(),
                item.memberCode(),
                item.memberName(),
                item.branchCode(),
                item.branchName(),
                item.packagePlanCode(),
                item.packagePlanName(),
                item.privateRoomBookingCode(),
                item.contractCode(),
                item.status(),
                item.totalAmount(),
                item.currency(),
                item.createdAt()
        );
    }
}
