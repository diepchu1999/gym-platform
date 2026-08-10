package com.gym.payment.application.service;

import com.gym.membership.api.PackagePlanRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.pt.api.PtSessionPassProvisioning;
import com.gym.pt.api.PtSessionPassRef;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaidPtSessionActivationServiceTests {
    @Test
    void marksOrderPaidThenProvisionsTierScopedPass() {
        OffsetDateTime activatedAt = OffsetDateTime.parse("2026-08-10T03:00:00Z");
        PackagePlanRef plan = new PackagePlanRef(
                3L,
                "PT-10",
                "10 PT sessions",
                "PT_SESSION",
                30,
                10,
                new BigDecimal("3000000.00"),
                "VND",
                false,
                false,
                true
        );
        CustomerOrder order = CustomerOrder.of(
                4L,
                "ORD-000004",
                2L,
                1L,
                OrderType.PT_SESSION,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                plan.price(),
                plan.currency(),
                "order-key",
                "fingerprint",
                activatedAt,
                activatedAt
        );
        WriteCustomerOrderPort writeOrderPort = mock(WriteCustomerOrderPort.class);
        ReadPaymentPort readPaymentPort = mock(ReadPaymentPort.class);
        PtSessionPassProvisioning provisioning = mock(PtSessionPassProvisioning.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        ReadPaymentPort.PaymentSource paid = mock(ReadPaymentPort.PaymentSource.class);
        when(writeOrderPort.markPendingPaid(order.code(), 5L)).thenReturn(1);
        when(provisioning.activatePaidOrder(
                order.memberId(),
                plan.id(),
                plan.totalSessions(),
                activatedAt,
                activatedAt.plusDays(plan.durationDays()),
                order.id()
        )).thenReturn(new PtSessionPassRef(
                6L,
                "PTP-000006",
                order.memberId(),
                7L,
                "PTT-000007",
                plan.totalSessions(),
                plan.totalSessions(),
                activatedAt,
                activatedAt.plusDays(plan.durationDays()),
                "ACTIVE",
                order.id()
        ));
        when(readPaymentPort.findById(5L)).thenReturn(Optional.of(paid));
        when(paid.payment()).thenReturn(mock(com.gym.payment.domain.Payment.class));
        when(paid.payment().code()).thenReturn("PAY-000005");
        when(paid.payment().id()).thenReturn(5L);
        when(paid.payment().method()).thenReturn(
                com.gym.payment.domain.PaymentMethod.ONLINE
        );
        when(paid.payment().amount()).thenReturn(plan.price());
        when(paid.payment().currency()).thenReturn(plan.currency());
        PaidPtSessionActivationService service = new PaidPtSessionActivationService(
                writeOrderPort,
                readPaymentPort,
                provisioning,
                outboxRecorder
        );

        ReadPaymentPort.PaymentSource result = service.activate(
                order,
                5L,
                new PreparedPtSessionPayment(plan),
                activatedAt,
                Map.of("provider", "MOCK")
        );

        assertSame(paid, result);
        InOrder sequence = inOrder(writeOrderPort, provisioning);
        sequence.verify(writeOrderPort).markPendingPaid(order.code(), 5L);
        sequence.verify(provisioning).activatePaidOrder(
                order.memberId(),
                plan.id(),
                plan.totalSessions(),
                activatedAt,
                activatedAt.plusDays(plan.durationDays()),
                order.id()
        );
    }
}
