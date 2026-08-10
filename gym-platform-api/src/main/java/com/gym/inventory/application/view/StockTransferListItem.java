package com.gym.inventory.application.view;

import java.time.OffsetDateTime;

public record StockTransferListItem(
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
}
