package com.gym.payment.application.service;

import com.gym.inventory.api.InventorySaleProvisioning;
import com.gym.inventory.api.InventorySaleRef;
import com.gym.inventory.api.InventorySaleType;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentMethod;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaidInventorySaleActivationServiceTests {
    private static final OffsetDateTime NOW =
            OffsetDateTime.parse("2026-08-08T03:00:00Z");
    private static final CustomerOrder ORDER = CustomerOrder.of(
            10L,
            "ORD-000010",
            3L,
            7L,
            OrderType.POS_PRODUCT,
            null,
            null,
            OrderStatus.PENDING_PAYMENT,
            new BigDecimal("30000.00"),
            "VND",
            "order-key",
            "fingerprint",
            NOW,
            NOW
    );

    private WriteCustomerOrderPort orders;
    private ReadPaymentPort payments;
    private InventorySaleProvisioning inventorySales;
    private PaidInventorySaleActivationService service;

    @BeforeEach
    void setUp() {
        orders = mock(WriteCustomerOrderPort.class);
        payments = mock(ReadPaymentPort.class);
        inventorySales = mock(InventorySaleProvisioning.class);
        service = new PaidInventorySaleActivationService(
                orders,
                payments,
                inventorySales,
                mock(OutboxRecorder.class)
        );
    }

    @Test
    void claimsOrderBeforeDeductingInventory() {
        ReadPaymentPort.PaymentSource paid = paidPayment();
        when(orders.markPendingPaid(ORDER.code(), 30L)).thenReturn(1);
        when(inventorySales.activate(any())).thenReturn(
                new InventorySaleRef(ORDER.code(), 2)
        );
        when(payments.findById(30L)).thenReturn(Optional.of(paid));

        ReadPaymentPort.PaymentSource result = service.activate(
                ORDER,
                30L,
                prepared(),
                NOW,
                Map.of("recordedByEmployeeCode", "EMP-000001")
        );

        assertSame(paid, result);
        InOrder sequence = inOrder(orders, inventorySales);
        sequence.verify(orders).markPendingPaid(ORDER.code(), 30L);
        sequence.verify(inventorySales).activate(any());
    }

    @Test
    void repeatedActivationStopsBeforeInventoryDeduction() {
        when(orders.markPendingPaid(ORDER.code(), 30L)).thenReturn(0);

        assertThrows(DomainException.class, () -> service.activate(
                ORDER,
                30L,
                prepared(),
                NOW,
                Map.of()
        ));

        verify(inventorySales, never()).activate(any());
    }

    private static PreparedInventorySalePayment prepared() {
        return new PreparedInventorySalePayment(
                InventorySaleType.POS_PRODUCT,
                99L,
                List.of(new InventorySaleProvisioning.Line(20L, 1L, 2))
        );
    }

    private static ReadPaymentPort.PaymentSource paidPayment() {
        ReadPaymentPort.PaymentSource paid = mock(ReadPaymentPort.PaymentSource.class);
        Payment payment = mock(Payment.class);
        when(paid.payment()).thenReturn(payment);
        when(payment.id()).thenReturn(30L);
        when(payment.code()).thenReturn("PAY-000030");
        when(payment.method()).thenReturn(PaymentMethod.COUNTER_CASH);
        when(payment.amount()).thenReturn(new BigDecimal("30000.00"));
        when(payment.currency()).thenReturn("VND");
        return paid;
    }
}
