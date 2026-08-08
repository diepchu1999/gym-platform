package com.gym.payment.application.command;

import com.gym.inventory.api.InventorySaleType;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateInventorySaleCommandTests {
    @Test
    void fingerprintDoesNotDependOnItemOrder() {
        CreateInventorySaleCommand first = command(List.of(
                new CreateInventorySaleCommand.RawItem("SKU-B", 2),
                new CreateInventorySaleCommand.RawItem("SKU-A", 1)
        ));
        CreateInventorySaleCommand second = command(List.of(
                new CreateInventorySaleCommand.RawItem("SKU-A", 1),
                new CreateInventorySaleCommand.RawItem("SKU-B", 2)
        ));

        assertEquals(first.requestFingerprint(), second.requestFingerprint());
        assertEquals(List.of("SKU-A", "SKU-B"), first.items().stream()
                .map(CreateInventorySaleCommand.Item::productSku)
                .toList());
    }

    @Test
    void rejectsDuplicateProductSku() {
        assertThrows(DomainException.class, () -> command(List.of(
                new CreateInventorySaleCommand.RawItem("SKU-A", 1),
                new CreateInventorySaleCommand.RawItem("SKU-A", 2)
        )));
    }

    private static CreateInventorySaleCommand command(
            List<CreateInventorySaleCommand.RawItem> items
    ) {
        return CreateInventorySaleCommand.from(
                "MEM-000001",
                "HCM-Q1",
                InventorySaleType.POS_PRODUCT,
                items,
                "inventory-sale-idempotency-key",
                "keycloak-user-id"
        );
    }
}
