package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.PurchaseOrderDetail;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PurchaseOrderResponse(
        String code,
        String partnerCode,
        String partnerName,
        String branchCode,
        String branchName,
        String status,
        BigDecimal totalAmount,
        List<Item> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static PurchaseOrderResponse fromDomain(PurchaseOrderDetail detail) {
        return new PurchaseOrderResponse(
                detail.code(),
                detail.partnerCode(),
                detail.partnerName(),
                detail.branchCode(),
                detail.branchName(),
                detail.status(),
                detail.totalAmount(),
                detail.items().stream().map(item -> new Item(
                        item.productSku(),
                        item.productName(),
                        item.trackBatch(),
                        item.quantity(),
                        item.unitCost(),
                        item.lineAmount()
                )).toList(),
                detail.createdAt(),
                detail.updatedAt()
        );
    }

    public record Item(
            String productSku,
            String productName,
            boolean trackBatch,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineAmount
    ) {
    }
}
