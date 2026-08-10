package com.gym.inventory.adapter.in.rest.admin.request;

import com.gym.inventory.application.command.CreatePurchaseOrderCommand;

import java.math.BigDecimal;
import java.util.List;

public record CreatePurchaseOrderRequest(
        String branchCode,
        String partnerCode,
        List<Item> items
) {
    public List<CreatePurchaseOrderCommand.ItemInput> toInputs() {
        if (items == null) {
            return null;
        }
        return items.stream()
                .map(item -> item == null
                        ? null
                        : new CreatePurchaseOrderCommand.ItemInput(
                                item.productSku(),
                                item.quantity(),
                                item.unitCost()
                        ))
                .toList();
    }

    public record Item(String productSku, Integer quantity, BigDecimal unitCost) {
    }
}
