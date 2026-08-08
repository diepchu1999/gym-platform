package com.gym.inventory.application.command;

import com.gym.inventory.domain.ProductPartnerType;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record CreateProductPartnerCommand(
        String branchCode,
        String name,
        ProductPartnerType type,
        String contact,
        String keycloakUserId
) {
    public static CreateProductPartnerCommand from(
            String branchCode,
            String name,
            String type,
            String contact,
            String keycloakUserId
    ) {
        return new CreateProductPartnerCommand(
                Validations.requireText(branchCode, "branchCode"),
                InventoryCommandValidation.requiredText(name, "name", 150),
                Enums.requireStrict(ProductPartnerType.class, "type", type),
                InventoryCommandValidation.optionalText(contact, "contact", 150),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
