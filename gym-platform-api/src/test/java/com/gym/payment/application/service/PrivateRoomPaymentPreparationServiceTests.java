package com.gym.payment.application.service;

import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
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

class PrivateRoomPaymentPreparationServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");
    private static final BigDecimal AMOUNT = new BigDecimal("300000.00");
    private static final CustomerOrder ORDER = CustomerOrder.of(
            4L,
            "ORD-000004",
            3L,
            1L,
            OrderType.PRIVATE_ROOM,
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

    private PrivateRoomPaymentDirectory directory;
    private PrivateRoomPaymentPreparationService service;

    @BeforeEach
    void setUp() {
        ReadCustomerOrderPort readPort = mock(ReadCustomerOrderPort.class);
        directory = mock(PrivateRoomPaymentDirectory.class);
        service = new PrivateRoomPaymentPreparationService(
                readPort,
                directory,
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );
        when(readPort.listItems(ORDER.id())).thenReturn(List.of(new CustomerOrderItem(
                5L,
                ORDER.id(),
                OrderItemType.SESSION,
                2L,
                "Private room booking BKG-000002",
                1,
                AMOUNT,
                AMOUNT,
                NOW
        )));
    }

    @Test
    void acceptsOnlyTheOrderClaimedByTheActiveBookingHold() {
        PrivateRoomPayableBookingRef booking = payable("VND", ORDER.id());
        when(directory.findPayableByBookingId(booking.bookingId()))
                .thenReturn(Optional.of(booking));

        PreparedPrivateRoomPayment prepared = service.prepare(ORDER);

        assertEquals(booking, prepared.booking());
    }

    @Test
    void rejectsCurrencyDifferentFromBookingSnapshot() {
        PrivateRoomPayableBookingRef booking = payable("USD", ORDER.id());
        when(directory.findPayableByBookingId(booking.bookingId()))
                .thenReturn(Optional.of(booking));

        assertThrows(DomainException.class, () -> service.prepare(ORDER));
    }

    private static PrivateRoomPayableBookingRef payable(
            String currency,
            long paymentOrderId
    ) {
        return new PrivateRoomPayableBookingRef(
                2L,
                "BKG-000002",
                ORDER.memberId(),
                ORDER.branchId(),
                "PENDING_PAYMENT",
                AMOUNT,
                currency,
                NOW.plusMinutes(15),
                paymentOrderId
        );
    }
}
