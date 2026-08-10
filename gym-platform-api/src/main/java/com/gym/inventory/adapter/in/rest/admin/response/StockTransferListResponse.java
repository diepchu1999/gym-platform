package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.StockTransferListItem;

import java.time.OffsetDateTime;

public record StockTransferListResponse(
        String code,
        String productSku,
        String productName,
        String fromBranchCode,
        String toBranchCode,
        int quantity,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime dispatchedAt,
        OffsetDateTime completedAt,
        OffsetDateTime cancelledAt
) {
    public static StockTransferListResponse fromDomain(StockTransferListItem item) {
        return new StockTransferListResponse(
                item.code(),
                item.productSku(),
                item.productName(),
                item.fromBranchCode(),
                item.toBranchCode(),
                item.quantity(),
                item.status(),
                item.createdAt(),
                item.dispatchedAt(),
                item.completedAt(),
                item.cancelledAt()
        );
    }
}
