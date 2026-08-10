package com.gym.inventory.application.command;

import com.gym.shared.validation.Validations;

public record PurchaseOrderActionCommand(String purchaseOrderCode, String keycloakUserId) {
    public static PurchaseOrderActionCommand from(
            String purchaseOrderCode,
            String keycloakUserId
    ) {
        return new PurchaseOrderActionCommand(
                InventoryCommandValidation.requiredText(
                        purchaseOrderCode,
                        "purchaseOrderCode",
                        30
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
