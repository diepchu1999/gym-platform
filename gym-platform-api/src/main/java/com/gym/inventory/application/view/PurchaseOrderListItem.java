package com.gym.inventory.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PurchaseOrderListItem(
        String code,
        String partnerCode,
        String partnerName,
        String branchCode,
        String branchName,
        String status,
        int itemCount,
        BigDecimal totalAmount,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
