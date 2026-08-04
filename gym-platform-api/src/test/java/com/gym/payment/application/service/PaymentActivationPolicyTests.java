package com.gym.payment.application.service;

import com.gym.contract.api.ContractRef;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentActivationPolicyTests {
    @Test
    void acceptsOnlySignedPendingContract() {
        OffsetDateTime signedAt = OffsetDateTime.now(ZoneOffset.UTC);

        assertDoesNotThrow(() -> PaymentActivationPolicy.requireSignedPendingContract(
                contract("PENDING_SIGNATURE", signedAt)
        ));
        assertThrows(
                DomainException.class,
                () -> PaymentActivationPolicy.requireSignedPendingContract(
                        contract("PENDING_SIGNATURE", null)
                )
        );
        assertThrows(
                DomainException.class,
                () -> PaymentActivationPolicy.requireSignedPendingContract(
                        contract("ACTIVE", signedAt)
                )
        );
    }

    private static ContractRef contract(String status, OffsetDateTime signedAt) {
        return new ContractRef(
                1,
                "CTR-000001",
                2,
                3,
                4,
                status,
                signedAt,
                null,
                null,
                new BigDecimal("100000.00"),
                "VND"
        );
    }
}
