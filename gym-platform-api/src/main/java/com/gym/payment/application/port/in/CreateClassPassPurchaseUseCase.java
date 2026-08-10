package com.gym.payment.application.port.in;

import com.gym.payment.application.command.CreateClassPassPurchaseCommand;
import com.gym.payment.application.view.OrderDetail;

public interface CreateClassPassPurchaseUseCase {
    OrderDetail handle(CreateClassPassPurchaseCommand command);
}
