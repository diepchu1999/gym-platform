package com.gym.payment.application.service;

import com.gym.massage.api.MassagePaidBookingRef;
import com.gym.massage.api.MassagePaymentProvisioning;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
class PaidMassageActivationService {
    private final WriteCustomerOrderPort writeOrderPort;
    private final ReadPaymentPort readPaymentPort;
    private final MassagePaymentProvisioning massageProvisioning;
    private final OutboxRecorder outboxRecorder;

    PaidMassageActivationService(
            WriteCustomerOrderPort writeOrderPort,
            ReadPaymentPort readPaymentPort,
            MassagePaymentProvisioning massageProvisioning,
            OutboxRecorder outboxRecorder
    ) {
        this.writeOrderPort = writeOrderPort;
        this.readPaymentPort = readPaymentPort;
        this.massageProvisioning = massageProvisioning;
        this.outboxRecorder = outboxRecorder;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    ReadPaymentPort.PaymentSource activate(
            CustomerOrder order,
            long paymentId,
            PreparedMassagePayment prepared,
            OffsetDateTime activatedAt,
            Map<String, ?> additionalEventFields
    ) {
        if (writeOrderPort.markPendingPaid(order.code(), paymentId) == 0) {
            throw DomainException.conflict(
                    "Order could not move from PENDING_PAYMENT to PAID"
            );
        }
        MassagePaidBookingRef booking = massageProvisioning.activatePaidBooking(
                prepared.booking().bookingId(),
                order.id(),
                order.totalAmount(),
                order.currency()
        );
        ReadPaymentPort.PaymentSource paid = readPaymentPort.findById(paymentId)
                .orElseThrow(() -> DomainException.notFound(
                        "Payment could not be reloaded after activation: " + paymentId
                ));

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("paymentCode", paid.payment().code());
        payload.put("orderCode", order.code());
        payload.put("bookingCode", booking.bookingCode());
        payload.put("paymentMethod", paid.payment().method().name());
        payload.put("amount", paid.payment().amount());
        payload.put("currency", paid.payment().currency());
        payload.put("paidAt", activatedAt.toString());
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
