package com.gym.payment.application.port.in;

import com.gym.payment.application.command.RecordCounterPaymentCommand;
import com.gym.payment.application.view.PaymentDetail;

public interface RecordCounterPaymentUseCase {
    PaymentDetail handle(RecordCounterPaymentCommand command);
}
