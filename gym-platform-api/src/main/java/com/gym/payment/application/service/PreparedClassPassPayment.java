package com.gym.payment.application.service;

import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.domain.OrderType;

record PreparedClassPassPayment(PackagePlanRef packagePlan) implements PreparedOrderPayment {
    @Override
    public OrderType orderType() {
        return OrderType.CLASS_PASS;
    }
}
