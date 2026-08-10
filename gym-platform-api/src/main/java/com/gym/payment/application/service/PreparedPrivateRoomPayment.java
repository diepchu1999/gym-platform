package com.gym.payment.application.service;

import com.gym.payment.domain.OrderType;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;

record PreparedPrivateRoomPayment(PrivateRoomPayableBookingRef booking)
        implements PreparedOrderPayment {
    @Override
    public OrderType orderType() {
        return OrderType.PRIVATE_ROOM;
    }
}
