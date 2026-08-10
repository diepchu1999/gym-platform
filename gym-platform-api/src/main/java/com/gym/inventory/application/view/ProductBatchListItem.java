package com.gym.inventory.application.view;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ProductBatchListItem(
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
}
