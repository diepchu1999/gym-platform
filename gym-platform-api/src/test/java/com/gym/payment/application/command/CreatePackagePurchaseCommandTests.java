package com.gym.payment.application.command;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreatePackagePurchaseCommandTests {
    @Test
    void fingerprintUsesNormalizedBusinessFields() {
        CreatePackagePurchaseCommand first = CreatePackagePurchaseCommand.from(
                " MEM-001 ",
                " HCM-Q1 ",
                " PP-MONTHLY ",
                1,
                "request-1",
                "keycloak-user"
        );
        CreatePackagePurchaseCommand replay = CreatePackagePurchaseCommand.from(
                "MEM-001",
                "HCM-Q1",
                "PP-MONTHLY",
                1,
                "request-1",
                "keycloak-user"
        );
        CreatePackagePurchaseCommand differentPlan = CreatePackagePurchaseCommand.from(
                "MEM-001",
                "HCM-Q1",
                "PP-YEARLY",
                1,
                "request-1",
                "keycloak-user"
        );

        assertEquals(first.requestFingerprint(), replay.requestFingerprint());
        assertNotEquals(first.requestFingerprint(), differentPlan.requestFingerprint());
    }

    @Test
    void packagePurchaseRequiresExactlyOnePackage() {
        assertThrows(
                DomainException.class,
                () -> CreatePackagePurchaseCommand.from(
                        "MEM-001",
                        "HCM-Q1",
                        "PP-MONTHLY",
                        2,
                        "request-1",
                        "keycloak-user"
                )
        );
    }

    @Test
    void idempotencyKeyIsRequiredAndBounded() {
        assertThrows(
                DomainException.class,
                () -> CreatePackagePurchaseCommand.from(
                        "MEM-001",
                        "HCM-Q1",
                        "PP-MONTHLY",
                        1,
                        " ",
                        "keycloak-user"
                )
        );
        assertThrows(
                DomainException.class,
                () -> CreatePackagePurchaseCommand.from(
                        "MEM-001",
                        "HCM-Q1",
                        "PP-MONTHLY",
                        1,
                        "x".repeat(101),
                        "keycloak-user"
                )
        );
    }
}
