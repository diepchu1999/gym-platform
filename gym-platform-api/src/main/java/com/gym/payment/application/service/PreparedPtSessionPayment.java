package com.gym.payment.application.service;

import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.domain.OrderType;

record PreparedPtSessionPayment(PackagePlanRef packagePlan)
        implements PreparedOrderPayment {
    @Override
    public OrderType orderType() {
        return OrderType.PT_SESSION;
    }
}
