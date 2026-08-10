package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.StockMovementListItem;

import java.time.OffsetDateTime;

public record StockMovementResponse(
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
    public static StockMovementResponse fromDomain(StockMovementListItem item) {
        return new StockMovementResponse(
                item.branchCode(),
                item.branchName(),
                item.productSku(),
                item.productName(),
                item.movementType(),
                item.quantity(),
                item.referenceType(),
                item.referenceCode(),
                item.createdByEmployeeCode(),
                item.createdByName(),
                item.createdAt()
        );
    }
}
