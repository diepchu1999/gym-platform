package com.gym.payment.application.command;

import com.gym.payment.domain.PaymentMethod;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecordCounterPaymentCommandTests {
    @Test
    void acceptsAndNormalizesCounterMethod() {
        RecordCounterPaymentCommand command = RecordCounterPaymentCommand.from(
                " ORD-000001 ",
                " counter_cash ",
                " request-1 ",
                " keycloak-user "
        );

        assertEquals("ORD-000001", command.orderCode());
        assertEquals(PaymentMethod.COUNTER_CASH, command.paymentMethod());
        assertEquals("request-1", command.idempotencyKey());
    }

    @Test
    void rejectsNonCounterMethods() {
        assertThrows(
                DomainException.class,
                () -> RecordCounterPaymentCommand.from(
                        "ORD-000001",
                        "ONLINE",
                        "request-1",
                        "keycloak-user"
                )
        );
    }
}
