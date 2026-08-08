package com.gym.inventory.application.command;

import com.gym.inventory.domain.ProductType;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.math.BigDecimal;

public record CreateProductCommand(
        String branchCode,
        String name,
        String category,
        ProductType productType,
        String partnerCode,
        BigDecimal price,
        String currency,
        boolean trackBatch,
        String keycloakUserId
) {
    public static CreateProductCommand from(
            String branchCode,
            String name,
            String category,
            String productType,
            String partnerCode,
            BigDecimal price,
            String currency,
            Boolean trackBatch,
            String keycloakUserId
    ) {
        return new CreateProductCommand(
                Validations.requireText(branchCode, "branchCode"),
                InventoryCommandValidation.requiredText(name, "name", 150),
                InventoryCommandValidation.optionalText(category, "category", 60),
                Enums.requireStrict(ProductType.class, "productType", productType),
                InventoryCommandValidation.optionalText(partnerCode, "partnerCode", 40),
                InventoryCommandValidation.nonNegativeMoney(price, "price"),
                InventoryCommandValidation.currencyOrVnd(currency),
                Boolean.TRUE.equals(trackBatch),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
