package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.ProductType;
import com.gym.inventory.domain.StockMovementType;
import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.OptionalInt;

public interface ReadInventoryStockPort {
    PageResponse<InventoryStockSource> searchStock(StockSearchCriteria criteria);

    PageResponse<StockMovementSource> searchMovements(MovementSearchCriteria criteria);

    OptionalInt findSaleableQuantity(
            long productId,
            long branchId,
            boolean trackBatch,
            LocalDate transactionDate
    );

    record StockSearchCriteria(
            long branchId,
            String keyword,
            ProductType productType,
            Boolean lowStock,
            int pageIndex,
            int size
    ) {
    }

    record MovementSearchCriteria(
            long branchId,
            String productSku,
            StockMovementType movementType,
            int pageIndex,
            int size
    ) {
    }

    record InventoryStockSource(
            String productSku,
            String productName,
            ProductType productType,
            long branchId,
            int quantity,
            int lowStockThreshold,
            boolean trackBatch,
            boolean productActive,
            OffsetDateTime updatedAt
    ) {
    }

    record StockMovementSource(
            String productSku,
            String productName,
            long branchId,
            StockMovementType movementType,
            int quantity,
            String referenceType,
            String referenceCode,
            Long createdBy,
            OffsetDateTime createdAt
    ) {
    }
}
