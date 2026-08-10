package com.gym.payment.application.port.in;

import com.gym.payment.application.command.CreateInventorySaleCommand;
import com.gym.payment.application.view.OrderDetail;

public interface CreateInventorySaleUseCase {
    OrderDetail handle(CreateInventorySaleCommand command);
}
