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
    private final InventorySalePaymentPreparationService inventorySalePreparation;

    OrderPaymentPreparationService(
            PackagePaymentPreparationService packagePreparation,
            ClassPassPaymentPreparationService classPassPreparation,
            PtSessionPaymentPreparationService ptSessionPreparation,
            PrivateRoomPaymentPreparationService privateRoomPreparation,
            MassagePaymentPreparationService massagePreparation,
            InventorySalePaymentPreparationService inventorySalePreparation
    ) {
        this.packagePreparation = packagePreparation;
        this.classPassPreparation = classPassPreparation;
        this.ptSessionPreparation = ptSessionPreparation;
        this.privateRoomPreparation = privateRoomPreparation;
        this.massagePreparation = massagePreparation;
        this.inventorySalePreparation = inventorySalePreparation;
    }

    PreparedOrderPayment prepare(CustomerOrder order) {
        return switch (order.orderType()) {
            case PACKAGE -> packagePreparation.prepare(order);
            case CLASS_PASS -> classPassPreparation.prepare(order);
            case PT_SESSION -> ptSessionPreparation.prepare(order);
            case PRIVATE_ROOM -> privateRoomPreparation.prepare(order);
            case MASSAGE -> massagePreparation.prepare(order);
            case POS_PRODUCT, PANTRY -> throw DomainException.validation(
                    "POS and pantry orders support counter payment only"
            );
            default -> throw DomainException.validation(
                    "Payment does not support orderType=" + order.orderType()
            );
        };
    }

    PreparedOrderPayment prepareCounter(CustomerOrder order, long soldByStaffId) {
        return switch (order.orderType()) {
            case POS_PRODUCT, PANTRY -> inventorySalePreparation.prepare(
                    order, soldByStaffId
            );
            default -> prepare(order);
        };
    }
}
