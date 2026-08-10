package com.gym.payment.application.service;

import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;

@Component
class PaidOrderActivationService {
    private final PaidPackageActivationService packageActivation;
    private final PaidClassPassActivationService classPassActivation;
    private final PaidPtSessionActivationService ptSessionActivation;
    private final PaidPrivateRoomActivationService privateRoomActivation;
    private final PaidMassageActivationService massageActivation;

    PaidOrderActivationService(
            PaidPackageActivationService packageActivation,
            PaidClassPassActivationService classPassActivation,
            PaidPtSessionActivationService ptSessionActivation,
            PaidPrivateRoomActivationService privateRoomActivation,
            PaidMassageActivationService massageActivation
    ) {
        this.packageActivation = packageActivation;
        this.classPassActivation = classPassActivation;
        this.ptSessionActivation = ptSessionActivation;
        this.privateRoomActivation = privateRoomActivation;
        this.massageActivation = massageActivation;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    ReadPaymentPort.PaymentSource activate(
            CustomerOrder order,
            long paymentId,
            PreparedOrderPayment prepared,
            OffsetDateTime activatedAt,
            Map<String, ?> additionalEventFields
    ) {
        if (prepared.orderType() != order.orderType()) {
            throw DomainException.conflict("Prepared payment does not match order type");
        }
        return switch (prepared) {
            case PreparedPackagePayment packagePayment -> packageActivation.activate(
                    order,
                    paymentId,
                    packagePayment,
                    activatedAt,
                    additionalEventFields
            );
            case PreparedClassPassPayment classPassPayment -> classPassActivation.activate(
                    order,
                    paymentId,
                    classPassPayment,
                    activatedAt,
                    additionalEventFields
            );
            case PreparedPtSessionPayment ptSessionPayment -> ptSessionActivation.activate(
                    order,
                    paymentId,
                    ptSessionPayment,
                    activatedAt,
                    additionalEventFields
            );
            case PreparedPrivateRoomPayment privateRoomPayment ->
                    privateRoomActivation.activate(
                            order,
                            paymentId,
                            privateRoomPayment,
                            activatedAt,
                            additionalEventFields
                    );
            case PreparedMassagePayment massagePayment -> massageActivation.activate(
                    order,
                    paymentId,
                    massagePayment,
                    activatedAt,
                    additionalEventFields
            );
            default -> throw DomainException.validation(
                    "Unsupported prepared order type: " + prepared.orderType()
            );
        };
    }
}
