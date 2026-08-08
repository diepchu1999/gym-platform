package com.gym.payment.application.service;

import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.massage.api.MassagePaymentDirectory;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MassagePaymentPreparationServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");
    private static final BigDecimal AMOUNT = new BigDecimal("300000.00");
    private static final CustomerOrder ORDER = CustomerOrder.of(
            4L,
            "ORD-000004",
            3L,
            1L,
            OrderType.MASSAGE,
            null,
            null,
            OrderStatus.PENDING_PAYMENT,
            AMOUNT,
            "VND",
            "order-key",
            "fingerprint",
            NOW,
            NOW
    );

    private MassagePaymentDirectory directory;
    private MassagePaymentPreparationService service;

    @BeforeEach
    void setUp() {
        ReadCustomerOrderPort readPort = mock(ReadCustomerOrderPort.class);
        directory = mock(MassagePaymentDirectory.class);
        service = new MassagePaymentPreparationService(
                readPort,
                directory,
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );
        when(readPort.listItems(ORDER.id())).thenReturn(List.of(new CustomerOrderItem(
                5L,
                ORDER.id(),
                OrderItemType.SESSION,
                2L,
                "Massage booking BKG-000002",
                1,
                AMOUNT,
                AMOUNT,
                NOW
        )));
    }

    @Test
    void acceptsOnlyTheOrderClaimedByTheActiveMassageHold() {
        MassagePayableBookingRef booking = payable("VND", ORDER.id());
        when(directory.findPayableByBookingId(booking.bookingId()))
                .thenReturn(Optional.of(booking));

        PreparedMassagePayment prepared = service.prepare(ORDER);

        assertEquals(booking, prepared.booking());
    }

    @Test
    void rejectsCurrencyDifferentFromServiceSnapshot() {
        MassagePayableBookingRef booking = payable("USD", ORDER.id());
        when(directory.findPayableByBookingId(booking.bookingId()))
                .thenReturn(Optional.of(booking));

        assertThrows(DomainException.class, () -> service.prepare(ORDER));
    }

    private static MassagePayableBookingRef payable(
            String currency,
            long paymentOrderId
    ) {
        return new MassagePayableBookingRef(
                2L,
                "BKG-000002",
                ORDER.memberId(),
                ORDER.branchId(),
                "PENDING_PAYMENT",
                "PENDING_PAYMENT",
                AMOUNT,
                currency,
                NOW.plusMinutes(15),
                "HELD",
                paymentOrderId,
                "MSV-000001",
                "Deep Tissue"
        );
    }
}
