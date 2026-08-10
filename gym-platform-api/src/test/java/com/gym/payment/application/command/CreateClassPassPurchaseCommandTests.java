package com.gym.payment.application.command;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateClassPassPurchaseCommandTests {
    @Test
    void normalizesBusinessFieldsAndProducesStableFingerprint() {
        CreateClassPassPurchaseCommand first = CreateClassPassPurchaseCommand.from(
                " MEM-001 ",
                " HCM-Q1 ",
                " PASS-10 ",
                1,
                " class-pass-order-1 ",
                " subject "
        );
        CreateClassPassPurchaseCommand replay = CreateClassPassPurchaseCommand.from(
                "MEM-001",
                "HCM-Q1",
                "PASS-10",
                1,
                "class-pass-order-1",
                "subject"
        );

        assertEquals(first.requestFingerprint(), replay.requestFingerprint());
        assertEquals("MEM-001", first.memberCode());
        assertEquals("HCM-Q1", first.branchCode());
        assertEquals("PASS-10", first.packagePlanCode());
    }

    @Test
    void requiresExactlyOneSaleUnit() {
        assertThrows(DomainException.class, () -> CreateClassPassPurchaseCommand.from(
                "MEM-001",
                "HCM-Q1",
                "PASS-10",
                2,
                "class-pass-order-1",
                "subject"
        ));
    }
}
