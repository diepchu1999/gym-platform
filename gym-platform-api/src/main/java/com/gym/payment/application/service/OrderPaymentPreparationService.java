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
    private final MassagePaymentPreparationService massagePreparation;

    OrderPaymentPreparationService(
            PackagePaymentPreparationService packagePreparation,
            ClassPassPaymentPreparationService classPassPreparation,
            PtSessionPaymentPreparationService ptSessionPreparation,
            PrivateRoomPaymentPreparationService privateRoomPreparation,
            MassagePaymentPreparationService massagePreparation
    ) {
        this.packagePreparation = packagePreparation;
        this.classPassPreparation = classPassPreparation;
        this.ptSessionPreparation = ptSessionPreparation;
        this.privateRoomPreparation = privateRoomPreparation;
        this.massagePreparation = massagePreparation;
    }

    PreparedOrderPayment prepare(CustomerOrder order) {
        return switch (order.orderType()) {
            case PACKAGE -> packagePreparation.prepare(order);
            case CLASS_PASS -> classPassPreparation.prepare(order);
            case PT_SESSION -> ptSessionPreparation.prepare(order);
            case PRIVATE_ROOM -> privateRoomPreparation.prepare(order);
            case MASSAGE -> massagePreparation.prepare(order);
            default -> throw DomainException.validation(
                    "Payment does not support orderType=" + order.orderType()
            );
        };
    }
}
