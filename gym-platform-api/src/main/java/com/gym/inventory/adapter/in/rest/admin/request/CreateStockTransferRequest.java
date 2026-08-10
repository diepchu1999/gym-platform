package com.gym.inventory.adapter.in.rest.admin.request;

public record CreateStockTransferRequest(
        String productSku,
        String fromBranchCode,
        String toBranchCode,
        Integer quantity
) {
}
