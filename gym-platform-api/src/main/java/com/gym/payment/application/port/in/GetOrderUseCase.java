package com.gym.payment.application.port.in;

import com.gym.payment.application.query.GetOrderQuery;
import com.gym.payment.application.view.OrderDetail;

@FunctionalInterface
public interface GetOrderUseCase {
    OrderDetail handle(GetOrderQuery query);
}
