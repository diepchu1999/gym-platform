package com.gym.inventory.application.view;

import java.time.OffsetDateTime;

public record StockMovementListItem(
        String branchCode,
        String branchName,
        String productSku,
        String productName,
        String movementType,
        int quantity,
        String referenceType,
        String referenceCode,
        String createdByEmployeeCode,
        String createdByName,
        OffsetDateTime createdAt
) {
}
