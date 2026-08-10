package com.gym.inventory.application.command;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record ReceivePurchaseOrderCommand(
        String purchaseOrderCode,
        List<BatchAllocation> batches,
        String keycloakUserId
) {
    public static ReceivePurchaseOrderCommand from(
            String purchaseOrderCode,
            List<BatchInput> batches,
            String keycloakUserId
    ) {
        List<BatchAllocation> normalized = batches == null
                ? List.of()
                : batches.stream().map(BatchAllocation::from).toList();
        Set<String> unique = new HashSet<>();
        for (BatchAllocation allocation : normalized) {
            if (!unique.add(allocation.productSku() + "\u0000" + allocation.batchNo())) {
                throw DomainException.validation(
                        "Duplicate batch allocation for product "
                                + allocation.productSku() + ": " + allocation.batchNo()
                );
            }
        }
        return new ReceivePurchaseOrderCommand(
                Validations.requireText(purchaseOrderCode, "purchaseOrderCode"),
                List.copyOf(normalized),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    public record BatchInput(
            String productSku,
            String batchNo,
            LocalDate expiryDate,
            Integer quantity
    ) {
    }

    public record BatchAllocation(
            String productSku,
            String batchNo,
            LocalDate expiryDate,
            int quantity
    ) {
        private static BatchAllocation from(BatchInput input) {
            if (input == null) {
                throw DomainException.validation("batches must not contain null items");
            }
            if (input.quantity() == null || input.quantity() <= 0) {
                throw DomainException.validation("batch quantity must be > 0");
            }
            return new BatchAllocation(
                    InventoryCommandValidation.requiredText(
                            input.productSku(), "productSku", 40
                    ),
                    InventoryCommandValidation.requiredText(
                            input.batchNo(), "batchNo", 60
                    ),
                    input.expiryDate(),
                    input.quantity()
            );
        }
    }
}
