package com.gym.inventory.domain;

import java.time.LocalDate;

public final class BatchExpiryPolicy {
    private BatchExpiryPolicy() {
    }

    public static boolean canIssue(LocalDate expiryDate, LocalDate transactionDate) {
        return expiryDate == null || !expiryDate.isBefore(transactionDate);
    }
}
