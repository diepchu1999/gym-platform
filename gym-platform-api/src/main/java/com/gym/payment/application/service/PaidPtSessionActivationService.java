package com.gym.payment.application.service;

import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.pt.api.PtSessionPassProvisioning;
import com.gym.pt.api.PtSessionPassRef;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
class PaidPtSessionActivationService {
    private final WriteCustomerOrderPort writeCustomerOrderPort;
    private final ReadPaymentPort readPaymentPort;
    private final PtSessionPassProvisioning sessionPassProvisioning;
    private final OutboxRecorder outboxRecorder;

    PaidPtSessionActivationService(
            WriteCustomerOrderPort writeCustomerOrderPort,
            ReadPaymentPort readPaymentPort,
            PtSessionPassProvisioning sessionPassProvisioning,
            OutboxRecorder outboxRecorder
    ) {
        this.writeCustomerOrderPort = writeCustomerOrderPort;
        this.readPaymentPort = readPaymentPort;
        this.sessionPassProvisioning = sessionPassProvisioning;
        this.outboxRecorder = outboxRecorder;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    ReadPaymentPort.PaymentSource activate(
            CustomerOrder order,
            long paymentId,
            PreparedPtSessionPayment prepared,
            OffsetDateTime activatedAt,
            Map<String, ?> additionalEventFields
    ) {
        ActivationPeriod period = ActivationPeriod.from(
                activatedAt,
                prepared.packagePlan().durationDays()
        );
        if (writeCustomerOrderPort.markPendingPaid(order.code(), paymentId) == 0) {
            throw DomainException.conflict(
                    "Order could not move from PENDING_PAYMENT to PAID"
            );
        }
        PtSessionPassRef sessionPass = sessionPassProvisioning.activatePaidOrder(
                order.memberId(),
                prepared.packagePlan().id(),
                prepared.packagePlan().totalSessions(),
                period.effectiveFrom(),
                period.effectiveTo(),
                order.id()
        );
        ReadPaymentPort.PaymentSource paid = readPaymentPort.findById(paymentId)
                .orElseThrow(() -> DomainException.notFound(
                        "Payment could not be reloaded after activation: " + paymentId
                ));

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("paymentCode", paid.payment().code());
        payload.put("orderCode", order.code());
        payload.put("ptSessionPassCode", sessionPass.code());
        payload.put("trainerTierCode", sessionPass.trainerTierCode());
        payload.put("paymentMethod", paid.payment().method().name());
        payload.put("amount", paid.payment().amount());
        payload.put("currency", paid.payment().currency());
        payload.put("paidAt", activatedAt.toString());
        payload.put("effectiveFrom", period.effectiveFrom().toString());
        payload.put("effectiveTo", period.effectiveTo().toString());
        payload.putAll(additionalEventFields);
        outboxRecorder.record(
                "payment",
                paid.payment().id(),
                "PaymentPaid",
                payload
        );
        return paid;
    }
}
