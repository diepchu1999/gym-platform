package com.gym.payment.application.service;

import com.gym.groupclass.api.ClassPassProvisioning;
import com.gym.groupclass.api.ClassPassRef;
import com.gym.membership.api.PackagePlanRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaidClassPassActivationServiceTests {
    @Test
    void marksOrderPaidThenProvisionsPassWithoutContractOrMembershipFlow() {
        OffsetDateTime activatedAt = OffsetDateTime.of(
                2026, 8, 6, 10, 0, 0, 0, ZoneOffset.UTC
        );
        PackagePlanRef plan = new PackagePlanRef(
                3L,
                "PASS-10",
                "10 class sessions",
                "CLASS_PASS",
                30,
                10,
                new BigDecimal("300000.00"),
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
                OrderType.CLASS_PASS,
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
        ClassPassProvisioning provisioning = mock(ClassPassProvisioning.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        ReadPaymentPort.PaymentSource paid = mock(ReadPaymentPort.PaymentSource.class);
        when(writeOrderPort.markPendingPaid(order.code(), 5L)).thenReturn(1);
        when(provisioning.activatePaidOrder(
                order.memberId(),
                plan.totalSessions(),
                activatedAt,
                activatedAt.plusDays(plan.durationDays()),
                order.id()
        )).thenReturn(new ClassPassRef(
                6L,
                "GCP-000006",
                order.memberId(),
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
        when(paid.payment().method()).thenReturn(com.gym.payment.domain.PaymentMethod.ONLINE);
        when(paid.payment().amount()).thenReturn(plan.price());
        when(paid.payment().currency()).thenReturn(plan.currency());
        PaidClassPassActivationService service = new PaidClassPassActivationService(
                writeOrderPort,
                readPaymentPort,
                provisioning,
                outboxRecorder
        );

        ReadPaymentPort.PaymentSource result = service.activate(
                order,
                5L,
                new PreparedClassPassPayment(plan),
                activatedAt,
                Map.of("provider", "MOCK")
        );

        assertSame(paid, result);
        InOrder sequence = inOrder(writeOrderPort, provisioning);
        sequence.verify(writeOrderPort).markPendingPaid(order.code(), 5L);
        sequence.verify(provisioning).activatePaidOrder(
                order.memberId(),
                plan.totalSessions(),
                activatedAt,
                activatedAt.plusDays(plan.durationDays()),
                order.id()
        );
    }
}
