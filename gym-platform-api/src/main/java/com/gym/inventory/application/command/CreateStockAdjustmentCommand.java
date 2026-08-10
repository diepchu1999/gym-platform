package com.gym.inventory.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.time.LocalDate;

public record CreateStockAdjustmentCommand(
        String branchCode,
        String productSku,
        String batchNo,
        LocalDate expiryDate,
        int quantityDelta,
        String reason,
        String keycloakUserId
) {
    public static CreateStockAdjustmentCommand from(
            String branchCode,
            String productSku,
            String batchNo,
            LocalDate expiryDate,
            Integer quantityDelta,
            String reason,
            String keycloakUserId
    ) {
        if (quantityDelta == null || quantityDelta == 0) {
            throw DomainException.validation("quantityDelta must not be 0");
        }
        return new CreateStockAdjustmentCommand(
                Validations.requireText(branchCode, "branchCode"),
                InventoryCommandValidation.requiredText(productSku, "productSku", 40),
                InventoryCommandValidation.optionalText(batchNo, "batchNo", 60),
                expiryDate,
                quantityDelta,
                InventoryCommandValidation.requiredText(reason, "reason", 1000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
