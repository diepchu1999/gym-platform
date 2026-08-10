package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.InventoryStockListItem;

import java.time.OffsetDateTime;

public record InventoryStockResponse(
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
    public static InventoryStockResponse fromDomain(InventoryStockListItem item) {
        return new InventoryStockResponse(
                item.branchCode(),
                item.branchName(),
                item.productSku(),
                item.productName(),
                item.productType(),
                item.quantity(),
                item.lowStockThreshold(),
                item.lowStock(),
                item.trackBatch(),
                item.productActive(),
                item.updatedAt()
        );
    }
}
