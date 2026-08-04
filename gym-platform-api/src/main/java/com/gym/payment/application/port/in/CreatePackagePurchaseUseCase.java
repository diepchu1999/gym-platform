package com.gym.payment.application.port.in;

import com.gym.payment.application.command.CreatePackagePurchaseCommand;
import com.gym.payment.application.view.OrderDetail;

@FunctionalInterface
public interface CreatePackagePurchaseUseCase {
    OrderDetail handle(CreatePackagePurchaseCommand command);
}
