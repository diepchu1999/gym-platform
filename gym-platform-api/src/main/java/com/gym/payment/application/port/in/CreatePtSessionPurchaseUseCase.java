package com.gym.payment.application.port.in;

import com.gym.payment.application.command.CreatePtSessionPurchaseCommand;
import com.gym.payment.application.view.OrderDetail;

public interface CreatePtSessionPurchaseUseCase {
    OrderDetail handle(CreatePtSessionPurchaseCommand command);
}
