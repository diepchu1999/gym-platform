package com.gym.payment.application.service;

import com.gym.inventory.api.InventorySaleProvisioning;
import com.gym.inventory.api.InventorySaleRef;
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
class PaidInventorySaleActivationService {
    private final WriteCustomerOrderPort orders;
    private final ReadPaymentPort payments;
    private final InventorySaleProvisioning inventorySales;
    private final OutboxRecorder outboxRecorder;

    PaidInventorySaleActivationService(
            WriteCustomerOrderPort orders,
            ReadPaymentPort payments,
            InventorySaleProvisioning inventorySales,
            OutboxRecorder outboxRecorder
    ) {
        this.orders = orders;
        this.payments = payments;
        this.inventorySales = inventorySales;
        this.outboxRecorder = outboxRecorder;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    ReadPaymentPort.PaymentSource activate(
            CustomerOrder order,
            long paymentId,
            PreparedInventorySalePayment prepared,
            OffsetDateTime activatedAt,
            Map<String, ?> additionalEventFields
    ) {
        if (orders.markPendingPaid(order.code(), paymentId) == 0) {
            throw DomainException.conflict(
                    "Order could not move from PENDING_PAYMENT to PAID"
            );
        }
        InventorySaleRef sale = inventorySales.activate(
                new InventorySaleProvisioning.Activation(
                        order.id(),
                        order.code(),
                        order.branchId(),
                        prepared.saleType(),
                        order.currency(),
                        prepared.soldByStaffId(),
                        prepared.lines()
                )
        );
        ReadPaymentPort.PaymentSource paid = payments.findById(paymentId)
                .orElseThrow(() -> DomainException.notFound(
                        "Payment could not be reloaded after inventory sale: " + paymentId
                ));

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("paymentCode", paid.payment().code());
        payload.put("orderCode", sale.orderCode());
        payload.put("saleType", prepared.saleType().name());
        payload.put("totalQuantity", sale.totalQuantity());
        payload.put("paymentMethod", paid.payment().method().name());
        payload.put("amount", paid.payment().amount());
        payload.put("currency", paid.payment().currency());
        payload.put("paidAt", activatedAt.toString());
        payload.putAll(additionalEventFields);
        outboxRecorder.record("payment", paid.payment().id(), "PaymentPaid", payload);
        return paid;
    }
}
