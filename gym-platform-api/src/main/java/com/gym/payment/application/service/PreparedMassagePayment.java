package com.gym.payment.application.service;

import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.payment.domain.OrderType;

record PreparedMassagePayment(MassagePayableBookingRef booking)
        implements PreparedOrderPayment {
    @Override
    public OrderType orderType() {
        return OrderType.MASSAGE;
    }
}
