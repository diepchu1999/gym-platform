package com.gym.payment.application.service;

import com.gym.payment.domain.CustomerOrder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class OrderPaymentPreparationService {
    private final PackagePaymentPreparationService packagePreparation;
    private final ClassPassPaymentPreparationService classPassPreparation;
    private final PtSessionPaymentPreparationService ptSessionPreparation;
    private final PrivateRoomPaymentPreparationService privateRoomPreparation;

    OrderPaymentPreparationService(
            PackagePaymentPreparationService packagePreparation,
            ClassPassPaymentPreparationService classPassPreparation,
            PtSessionPaymentPreparationService ptSessionPreparation,
            PrivateRoomPaymentPreparationService privateRoomPreparation
    ) {
        this.packagePreparation = packagePreparation;
        this.classPassPreparation = classPassPreparation;
        this.ptSessionPreparation = ptSessionPreparation;
        this.privateRoomPreparation = privateRoomPreparation;
    }

    PreparedOrderPayment prepare(CustomerOrder order) {
        return switch (order.orderType()) {
            case PACKAGE -> packagePreparation.prepare(order);
            case CLASS_PASS -> classPassPreparation.prepare(order);
            case PT_SESSION -> ptSessionPreparation.prepare(order);
            case PRIVATE_ROOM -> privateRoomPreparation.prepare(order);
            default -> throw DomainException.validation(
                    "Payment does not support orderType=" + order.orderType()
            );
        };
    }
}
