package com.gym.payment.application.port.in;

import com.gym.payment.application.command.CreateMassagePurchaseCommand;
import com.gym.payment.application.view.OrderDetail;

public interface CreateMassagePurchaseUseCase {
    OrderDetail handle(CreateMassagePurchaseCommand command);
}
