package com.gym.inventory.application.view;

import java.time.OffsetDateTime;

public record InventoryStockListItem(
        String branchCode,
        String branchName,
        String productSku,
        String productName,
        String productType,
        int quantity,
        int lowStockThreshold,
        boolean lowStock,
        boolean trackBatch,
        boolean productActive,
        OffsetDateTime updatedAt
) {
}
