package com.gym.inventory.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

public record CreateStockTransferCommand(
        String productSku,
        String fromBranchCode,
        String toBranchCode,
        int quantity,
        String keycloakUserId
) {
    public static CreateStockTransferCommand from(
            String productSku,
            String fromBranchCode,
            String toBranchCode,
            Integer quantity,
            String keycloakUserId
    ) {
        String from = Validations.requireText(fromBranchCode, "fromBranchCode");
        String to = Validations.requireText(toBranchCode, "toBranchCode");
        if (from.equals(to)) {
            throw DomainException.validation(
                    "fromBranchCode and toBranchCode must be different"
            );
        }
        if (quantity == null || quantity <= 0) {
            throw DomainException.validation("quantity must be > 0");
        }
        return new CreateStockTransferCommand(
                InventoryCommandValidation.requiredText(productSku, "productSku", 40),
                from,
                to,
                quantity,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
