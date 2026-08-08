package com.gym.inventory.application.view;

import java.time.OffsetDateTime;

public record StockAdjustmentDetail(
        String code,
        String productSku,
        String productName,
        String branchCode,
        String branchName,
        String batchNo,
        int quantityDelta,
        String reason,
        String createdByEmployeeCode,
        OffsetDateTime createdAt
) {
}
