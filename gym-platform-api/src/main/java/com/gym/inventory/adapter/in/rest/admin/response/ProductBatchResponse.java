package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.ProductBatchListItem;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ProductBatchResponse(
        String productSku,
        String productName,
        String branchCode,
        String branchName,
        String batchNo,
        LocalDate expiryDate,
        int quantity,
        boolean expired,
        OffsetDateTime updatedAt
) {
    public static ProductBatchResponse fromDomain(ProductBatchListItem item) {
        return new ProductBatchResponse(
                item.productSku(),
                item.productName(),
                item.branchCode(),
                item.branchName(),
                item.batchNo(),
                item.expiryDate(),
                item.quantity(),
                item.expired(),
                item.updatedAt()
        );
    }
}
