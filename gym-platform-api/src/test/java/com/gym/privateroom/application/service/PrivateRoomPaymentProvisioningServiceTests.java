package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.api.PrivateRoomPaidBookingRef;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.domain.QuotaReservationStatus;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrivateRoomPaymentProvisioningServiceTests {
    private static final long BOOKING_ID = 20L;
    private static final long ORDER_ID = 40L;
    private static final BigDecimal PAID_AMOUNT = new BigDecimal("300000");
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");

    private ReadPrivateRoomPort readPort;
    private WritePrivateRoomPort writePort;
    private BookingDirectory bookingDirectory;
    private BookingProvisioning bookingProvisioning;
    private PrivateRoomPaymentProvisioningService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPrivateRoomPort.class);
        writePort = mock(WritePrivateRoomPort.class);
        bookingDirectory = mock(BookingDirectory.class);
        bookingProvisioning = mock(BookingProvisioning.class);
        service = new PrivateRoomPaymentProvisioningService(
                readPort,
                writePort,
                bookingDirectory,
                bookingProvisioning,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );
        when(readPort.findBookingByBookingId(BOOKING_ID))
                .thenReturn(Optional.of(ownedBooking()));
    }

    @Test
    void paymentConsumesReservationBeforeConfirmingBooking() {
        BookingRef pending = new BookingRef(BOOKING_ID, "BKG-000001", "PENDING_PAYMENT");
        BookingRef confirmed = new BookingRef(BOOKING_ID, "BKG-000001", "CONFIRMED");
        when(bookingDirectory.findRefsByIds(List.of(BOOKING_ID)))
                .thenReturn(List.of(pending));
        when(writePort.consumeHeldReservation(BOOKING_ID, NOW))
                .thenReturn(new WritePrivateRoomPort.QuotaMoveResult(1, 1));
        when(bookingProvisioning.confirmAfterPayment(BOOKING_ID)).thenReturn(confirmed);

        PrivateRoomPaidBookingRef result = service.activatePaidBooking(
                BOOKING_ID,
                ORDER_ID,
                PAID_AMOUNT,
                "vnd"
        );

        assertEquals("CONFIRMED", result.status());
        InOrder order = inOrder(writePort, bookingProvisioning);
        order.verify(writePort).consumeHeldReservation(BOOKING_ID, NOW);
        order.verify(bookingProvisioning).confirmAfterPayment(BOOKING_ID);
    }

    @Test
    void claimPaymentOrderUsesOneGuardedWrite() {
        when(writePort.claimPaymentOrder(BOOKING_ID, ORDER_ID)).thenReturn(1);

        service.claimPaymentOrder(BOOKING_ID, ORDER_ID);

        verify(writePort).claimPaymentOrder(BOOKING_ID, ORDER_ID);
    }

    @Test
    void secondPaymentOrderCannotClaimTheSameBooking() {
        when(writePort.claimPaymentOrder(BOOKING_ID, ORDER_ID)).thenReturn(0);

        assertThrows(
                DomainException.class,
                () -> service.claimPaymentOrder(BOOKING_ID, ORDER_ID)
        );
    }

    @Test
    void callbackReplayReturnsConfirmedBookingWithoutMovingQuotaAgain() {
        BookingRef confirmed = new BookingRef(BOOKING_ID, "BKG-000001", "CONFIRMED");
        when(bookingDirectory.findRefsByIds(List.of(BOOKING_ID)))
                .thenReturn(List.of(confirmed));
        when(readPort.findReservationByBookingId(BOOKING_ID))
                .thenReturn(Optional.of(new ReadPrivateRoomPort.QuotaReservationSource(
                        8L,
                        BOOKING_ID,
                        7L,
                        60,
                        NOW.plusMinutes(15),
                        QuotaReservationStatus.CONSUMED,
                        NOW,
                        null
                )));

        PrivateRoomPaidBookingRef result = service.activatePaidBooking(
                BOOKING_ID,
                ORDER_ID,
                PAID_AMOUNT,
                "VND"
        );

        assertEquals("CONFIRMED", result.status());
        verify(writePort, never()).consumeHeldReservation(anyLong(), any());
        verify(bookingProvisioning, never()).confirmAfterPayment(anyLong());
    }

    @Test
    void paymentAmountMustMatchTheBookingSnapshot() {
        assertThrows(
                DomainException.class,
                () -> service.activatePaidBooking(
                        BOOKING_ID,
                        ORDER_ID,
                        new BigDecimal("299999"),
                        "VND"
                )
        );

        verify(writePort, never()).consumeHeldReservation(anyLong(), any());
        verify(bookingProvisioning, never()).confirmAfterPayment(anyLong());
    }

    private static ReadPrivateRoomPort.PrivateRoomBookingSource ownedBooking() {
        return new ReadPrivateRoomPort.PrivateRoomBookingSource(
                30L,
                BOOKING_ID,
                5L,
                2L,
                7L,
                120,
                60,
                60,
                PAID_AMOUNT,
                new BigDecimal("300000"),
                "VND",
                NOW.plusMinutes(15),
                ORDER_ID,
                null,
                NOW
        );
    }
}
