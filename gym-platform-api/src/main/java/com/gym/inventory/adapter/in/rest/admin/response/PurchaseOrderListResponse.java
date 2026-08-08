package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.PurchaseOrderListItem;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PurchaseOrderListResponse(
        String code,
        String partnerCode,
        String partnerName,
        String branchCode,
        String branchName,
        String status,
        int itemCount,
        BigDecimal totalAmount,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static PurchaseOrderListResponse fromDomain(PurchaseOrderListItem item) {
        return new PurchaseOrderListResponse(
                item.code(),
                item.partnerCode(),
                item.partnerName(),
                item.branchCode(),
                item.branchName(),
                item.status(),
                item.itemCount(),
                item.totalAmount(),
                item.createdAt(),
                item.updatedAt()
        );
    }
}
