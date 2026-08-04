package com.gym.payment.application.service;

import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.view.PaymentDetail;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentCallbackCommandServiceTests {
    @Test
    void uniqueRaceReturnsTheDatabaseAuthoritativeReplay() {
        OnlinePaymentSettlementService settlement = mock(OnlinePaymentSettlementService.class);
        PaymentCallbackCommandService service = new PaymentCallbackCommandService(settlement);
        PaymentCallbackCommand command = callback();
        PaymentDetail replay = mock(PaymentDetail.class);
        DataIntegrityViolationException uniqueViolation = new DataIntegrityViolationException(
                "duplicate provider transaction",
                new SQLException(
                        "duplicate key violates unique constraint ux_payment_provider_txn",
                        "23505"
                )
        );
        when(settlement.settle(command)).thenThrow(uniqueViolation);
        when(settlement.replayAfterProviderTransactionConflict(command)).thenReturn(replay);

        PaymentDetail result = service.handle(command);

        assertSame(replay, result);
        verify(settlement).replayAfterProviderTransactionConflict(command);
    }

    @Test
    void nonUniqueDataFailureIsNotTreatedAsReplay() {
        OnlinePaymentSettlementService settlement = mock(OnlinePaymentSettlementService.class);
        PaymentCallbackCommandService service = new PaymentCallbackCommandService(settlement);
        PaymentCallbackCommand command = callback();
        DataIntegrityViolationException failure = new DataIntegrityViolationException(
                "check constraint",
                new SQLException("check", "23514")
        );
        when(settlement.settle(command)).thenThrow(failure);

        assertThrows(DataIntegrityViolationException.class, () -> service.handle(command));
    }

    private static PaymentCallbackCommand callback() {
        return PaymentCallbackCommand.from(
                "MOCK",
                "txn-1",
                "PAY-000001",
                "PAID",
                new BigDecimal("500000.00"),
                "VND"
        );
    }
}
