package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.StockTransferDetail;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record StockTransferResponse(
        String code,
        String productSku,
        String productName,
        boolean trackBatch,
        String fromBranchCode,
        String fromBranchName,
        String toBranchCode,
        String toBranchName,
        int quantity,
        String status,
        String createdByEmployeeCode,
        List<BatchResponse> batches,
        OffsetDateTime createdAt,
        OffsetDateTime dispatchedAt,
        OffsetDateTime completedAt,
        OffsetDateTime cancelledAt
) {
    public static StockTransferResponse fromDomain(StockTransferDetail detail) {
        return new StockTransferResponse(
                detail.code(),
                detail.productSku(),
                detail.productName(),
                detail.trackBatch(),
                detail.fromBranchCode(),
                detail.fromBranchName(),
                detail.toBranchCode(),
                detail.toBranchName(),
                detail.quantity(),
                detail.status(),
                detail.createdByEmployeeCode(),
                detail.batches().stream().map(batch -> new BatchResponse(
                        batch.batchNo(), batch.expiryDate(), batch.quantity()
                )).toList(),
                detail.createdAt(),
                detail.dispatchedAt(),
                detail.completedAt(),
                detail.cancelledAt()
        );
    }

    public record BatchResponse(
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
    }
}
