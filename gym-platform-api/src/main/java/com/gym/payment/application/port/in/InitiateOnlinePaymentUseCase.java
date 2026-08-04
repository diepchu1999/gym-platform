package com.gym.payment.application.port.in;

import com.gym.payment.application.command.InitiateOnlinePaymentCommand;
import com.gym.payment.application.view.PaymentDetail;

public interface InitiateOnlinePaymentUseCase {
    PaymentDetail handle(InitiateOnlinePaymentCommand command);
}
