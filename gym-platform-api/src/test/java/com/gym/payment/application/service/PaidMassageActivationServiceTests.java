package com.gym.payment.application.service;

import com.gym.massage.api.MassagePaidBookingRef;
import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.massage.api.MassagePaymentProvisioning;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaidMassageActivationServiceTests {
    @Test
    void marksOrderPaidThenActivatesOnlyItsClaimedMassageBooking() {
        OffsetDateTime activatedAt = OffsetDateTime.parse("2026-08-10T02:00:00Z");
        BigDecimal amount = new BigDecimal("300000.00");
        CustomerOrder order = CustomerOrder.of(
                4L,
                "ORD-000004",
                3L,
                1L,
                OrderType.MASSAGE,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                amount,
                "VND",
                "order-key",
                "fingerprint",
                activatedAt,
                activatedAt
        );
        MassagePayableBookingRef booking = new MassagePayableBookingRef(
                2L,
                "BKG-000002",
                order.memberId(),
                order.branchId(),
                "PENDING_PAYMENT",
                "PENDING_PAYMENT",
                amount,
                order.currency(),
                activatedAt.plusMinutes(15),
                "HELD",
                order.id(),
                "MSV-000001",
                "Deep Tissue"
        );
        WriteCustomerOrderPort writeOrder = mock(WriteCustomerOrderPort.class);
        ReadPaymentPort readPayment = mock(ReadPaymentPort.class);
        MassagePaymentProvisioning provisioning = mock(MassagePaymentProvisioning.class);
        ReadPaymentPort.PaymentSource paid = mock(ReadPaymentPort.PaymentSource.class);
        when(writeOrder.markPendingPaid(order.code(), 5L)).thenReturn(1);
        when(provisioning.activatePaidBooking(
                booking.bookingId(),
                order.id(),
                amount,
                order.currency()
        )).thenReturn(new MassagePaidBookingRef(
                booking.bookingId(),
                booking.bookingCode(),
                "CONFIRMED"
        ));
        when(readPayment.findById(5L)).thenReturn(Optional.of(paid));
        when(paid.payment()).thenReturn(mock(com.gym.payment.domain.Payment.class));
        when(paid.payment().code()).thenReturn("PAY-000005");
        when(paid.payment().id()).thenReturn(5L);
        when(paid.payment().method()).thenReturn(
                com.gym.payment.domain.PaymentMethod.ONLINE
        );
        when(paid.payment().amount()).thenReturn(amount);
        when(paid.payment().currency()).thenReturn("VND");
        PaidMassageActivationService service = new PaidMassageActivationService(
                writeOrder,
                readPayment,
                provisioning,
                mock(OutboxRecorder.class)
        );

        ReadPaymentPort.PaymentSource result = service.activate(
                order,
                5L,
                new PreparedMassagePayment(booking),
                activatedAt,
                Map.of("provider", "MOCK")
        );

        assertSame(paid, result);
        InOrder sequence = inOrder(writeOrder, provisioning);
        sequence.verify(writeOrder).markPendingPaid(order.code(), 5L);
        sequence.verify(provisioning).activatePaidBooking(
                booking.bookingId(),
                order.id(),
                amount,
                order.currency()
        );
    }
}
