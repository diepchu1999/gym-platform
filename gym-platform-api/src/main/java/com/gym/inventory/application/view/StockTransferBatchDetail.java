package com.gym.inventory.application.view;

import java.time.LocalDate;

public record StockTransferBatchDetail(
        String batchNo,
        LocalDate expiryDate,
        int quantity
) {
}
