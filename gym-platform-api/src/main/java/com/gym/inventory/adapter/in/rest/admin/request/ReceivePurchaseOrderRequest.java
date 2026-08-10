package com.gym.inventory.adapter.in.rest.admin.request;

import com.gym.inventory.application.command.ReceivePurchaseOrderCommand;

import java.time.LocalDate;
import java.util.List;

public record ReceivePurchaseOrderRequest(List<BatchAllocationRequest> batches) {
    public List<ReceivePurchaseOrderCommand.BatchInput> toInputs() {
        return batches == null
                ? List.of()
                : batches.stream()
                        .map(batch -> batch == null
                                ? null
                                : new ReceivePurchaseOrderCommand.BatchInput(
                                        batch.productSku(),
                                        batch.batchNo(),
                                        batch.expiryDate(),
                                        batch.quantity()
                                ))
                        .toList();
    }

    public record BatchAllocationRequest(
            String productSku,
            String batchNo,
            LocalDate expiryDate,
            Integer quantity
    ) {
    }
}
