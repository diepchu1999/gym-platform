package com.gym.payment.application.service;

import com.gym.inventory.api.InventorySaleProvisioning;
import com.gym.inventory.api.InventorySaleType;
import com.gym.payment.domain.OrderType;

import java.util.List;

record PreparedInventorySalePayment(
        InventorySaleType saleType,
        long soldByStaffId,
        List<InventorySaleProvisioning.Line> lines
) implements PreparedOrderPayment {
    PreparedInventorySalePayment {
        lines = List.copyOf(lines);
    }

    @Override
    public OrderType orderType() {
        return OrderType.valueOf(saleType.name());
    }
}
