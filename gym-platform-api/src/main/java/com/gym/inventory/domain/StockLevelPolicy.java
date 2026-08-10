package com.gym.inventory.domain;

public final class StockLevelPolicy {
    private StockLevelPolicy() {
    }

    public static boolean isLowStock(int quantity, int lowStockThreshold) {
        if (quantity < 0 || lowStockThreshold < 0) {
            throw new IllegalArgumentException("Stock quantity and threshold must be non-negative");
        }
        return quantity <= lowStockThreshold;
    }
}
