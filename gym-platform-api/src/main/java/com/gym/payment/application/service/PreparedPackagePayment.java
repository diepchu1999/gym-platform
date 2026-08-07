package com.gym.payment.application.service;

import com.gym.contract.api.ContractRef;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.domain.OrderType;

record PreparedPackagePayment(PackagePlanRef packagePlan, ContractRef contract)
        implements PreparedOrderPayment {
    @Override
    public OrderType orderType() {
        return OrderType.PACKAGE;
    }
}
