package com.gym.payment.application.port.in;

import com.gym.payment.application.command.CreatePrivateRoomPurchaseCommand;
import com.gym.payment.application.view.OrderDetail;

public interface CreatePrivateRoomPurchaseUseCase {
    OrderDetail handle(CreatePrivateRoomPurchaseCommand command);
}
