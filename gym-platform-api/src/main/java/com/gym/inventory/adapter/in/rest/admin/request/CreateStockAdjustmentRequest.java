package com.gym.inventory.adapter.in.rest.admin.request;

import java.time.LocalDate;

public record CreateStockAdjustmentRequest(
        String branchCode,
        String productSku,
        String batchNo,
        LocalDate expiryDate,
        Integer quantityDelta,
        String reason
) {
}
