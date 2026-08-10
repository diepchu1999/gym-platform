package com.gym.inventory.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record CreatePurchaseOrderCommand(
        String branchCode,
        String partnerCode,
        List<Item> items,
        String keycloakUserId
) {
    private static final int MAX_ITEMS = 100;

    public static CreatePurchaseOrderCommand from(
            String branchCode,
            String partnerCode,
            List<ItemInput> items,
            String keycloakUserId
    ) {
        if (items == null || items.isEmpty()) {
            throw DomainException.validation("items must contain at least one product");
        }
        if (items.size() > MAX_ITEMS) {
            throw DomainException.validation("items must not exceed " + MAX_ITEMS + " entries");
        }
        Set<String> productSkus = new HashSet<>();
        List<Item> normalizedItems = items.stream().map(input -> {
            if (input == null) {
                throw DomainException.validation("items must not contain null entries");
            }
            String sku = InventoryCommandValidation.requiredText(
                    input.productSku(),
                    "productSku",
                    40
            );
            if (!productSkus.add(sku)) {
                throw DomainException.validation("Duplicate productSku in items: " + sku);
            }
            return new Item(
                    sku,
                    Validations.requirePositive(input.quantity(), "quantity"),
                    InventoryCommandValidation.nonNegativeMoney(
                            input.unitCost(),
                            "unitCost"
                    )
            );
        }).toList();
        return new CreatePurchaseOrderCommand(
                Validations.requireText(branchCode, "branchCode"),
                InventoryCommandValidation.requiredText(partnerCode, "partnerCode", 40),
                normalizedItems,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public record Item(String productSku, int quantity, BigDecimal unitCost) {
        public BigDecimal lineAmount() {
            return unitCost.multiply(BigDecimal.valueOf(quantity));
        }
    }

    public record ItemInput(String productSku, Integer quantity, BigDecimal unitCost) {
    }
}
