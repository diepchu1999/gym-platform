package com.gym.payment.application.service;

import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.port.in.HandlePaymentCallbackUseCase;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.shared.persistence.SqlErrors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
class PaymentCallbackCommandService implements HandlePaymentCallbackUseCase {
    private final OnlinePaymentSettlementService settlementService;

    PaymentCallbackCommandService(OnlinePaymentSettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @Override
    public PaymentDetail handle(PaymentCallbackCommand command) {
        try {
            return settlementService.settle(command);
        } catch (DataIntegrityViolationException exception) {
            if (!SqlErrors.mentionsConstraint(exception, "ux_payment_provider_txn")) {
                throw exception;
            }
            // Provider retries and concurrent delivery are normal. The losing transaction
            // rolls back, then this read returns the DB-authoritative completed result.
            return settlementService.replayAfterProviderTransactionConflict(command);
        }
    }
}
