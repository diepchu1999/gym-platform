package com.gym.payment.application.port.in;

import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.view.PaymentDetail;

public interface HandlePaymentCallbackUseCase {
    PaymentDetail handle(PaymentCallbackCommand command);
}
