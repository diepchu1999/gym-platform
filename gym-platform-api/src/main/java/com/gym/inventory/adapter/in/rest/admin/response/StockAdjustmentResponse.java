package com.gym.inventory.adapter.in.rest.admin.response;

import com.gym.inventory.application.view.StockAdjustmentDetail;

import java.time.OffsetDateTime;

public record StockAdjustmentResponse(
        String code,
        String productSku,
        String productName,
        String branchCode,
        String branchName,
        String batchNo,
        int quantityDelta,
        String reason,
        String createdByEmployeeCode,
        OffsetDateTime createdAt
) {
    public static StockAdjustmentResponse fromDomain(StockAdjustmentDetail detail) {
        return new StockAdjustmentResponse(
                detail.code(),
                detail.productSku(),
                detail.productName(),
                detail.branchCode(),
                detail.branchName(),
                detail.batchNo(),
                detail.quantityDelta(),
                detail.reason(),
                detail.createdByEmployeeCode(),
                detail.createdAt()
        );
    }
}
