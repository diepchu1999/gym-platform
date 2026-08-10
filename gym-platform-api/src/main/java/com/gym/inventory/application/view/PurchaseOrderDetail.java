package com.gym.inventory.application.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PurchaseOrderDetail(
        String code,
        String partnerCode,
        String partnerName,
        String branchCode,
        String branchName,
        String status,
        BigDecimal totalAmount,
        List<PurchaseOrderItemDetail> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
