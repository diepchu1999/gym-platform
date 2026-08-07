package com.gym.payment.application.service;

import com.gym.payment.domain.CustomerOrder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class OrderPaymentPreparationService {
    private final PackagePaymentPreparationService packagePreparation;
    private final ClassPassPaymentPreparationService classPassPreparation;

    OrderPaymentPreparationService(
            PackagePaymentPreparationService packagePreparation,
            ClassPassPaymentPreparationService classPassPreparation
    ) {
        this.packagePreparation = packagePreparation;
        this.classPassPreparation = classPassPreparation;
    }

    PreparedOrderPayment prepare(CustomerOrder order) {
        return switch (order.orderType()) {
            case PACKAGE -> packagePreparation.prepare(order);
            case CLASS_PASS -> classPassPreparation.prepare(order);
            default -> throw DomainException.validation(
                    "Payment does not support orderType=" + order.orderType()
            );
        };
    }
}
