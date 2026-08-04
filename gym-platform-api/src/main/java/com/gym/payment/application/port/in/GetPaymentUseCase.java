package com.gym.payment.application.port.in;

import com.gym.payment.application.query.GetPaymentQuery;
import com.gym.payment.application.view.PaymentDetail;

public interface GetPaymentUseCase {
    PaymentDetail handle(GetPaymentQuery query);
}
