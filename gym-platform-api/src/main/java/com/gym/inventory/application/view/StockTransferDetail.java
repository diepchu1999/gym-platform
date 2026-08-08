package com.gym.inventory.application.view;

import java.time.OffsetDateTime;
import java.util.List;

public record StockTransferDetail(
        String code,
        String productSku,
        String productName,
        boolean trackBatch,
        String fromBranchCode,
        String fromBranchName,
        String toBranchCode,
        String toBranchName,
        int quantity,
        String status,
        String createdByEmployeeCode,
        List<StockTransferBatchDetail> batches,
        OffsetDateTime createdAt,
        OffsetDateTime dispatchedAt,
        OffsetDateTime completedAt,
        OffsetDateTime cancelledAt
) {
}
