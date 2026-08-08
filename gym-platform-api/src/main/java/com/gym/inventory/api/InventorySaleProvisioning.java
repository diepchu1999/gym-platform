package com.gym.inventory.api;

import java.util.List;

/** Trusted counter-payment activation for POS and pantry stock sales. */
public interface InventorySaleProvisioning {
    InventorySaleRef activate(Activation activation);

    record Activation(
            long orderId,
            String orderCode,
            long branchId,
            InventorySaleType saleType,
            String currency,
            long soldByStaffId,
            List<Line> lines
    ) {
        public Activation {
            lines = List.copyOf(lines);
        }
    }

    record Line(long orderItemId, long productId, int quantity) {
    }
}
