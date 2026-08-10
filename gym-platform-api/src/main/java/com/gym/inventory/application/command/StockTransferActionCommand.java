package com.gym.inventory.application.command;

import com.gym.shared.validation.Validations;

public record StockTransferActionCommand(
        String transferCode,
        String keycloakUserId
) {
    public static StockTransferActionCommand from(
            String transferCode,
            String keycloakUserId
    ) {
        return new StockTransferActionCommand(
                Validations.requireText(transferCode, "transferCode"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
