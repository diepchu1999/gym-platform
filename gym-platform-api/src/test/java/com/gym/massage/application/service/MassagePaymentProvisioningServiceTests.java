package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingPaymentRef;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.massage.api.MassagePaidBookingRef;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MassagePaymentProvisioningServiceTests {
    private static final long BOOKING_ID = 20L;
    private static final long ORDER_ID = 40L;
    private static final BigDecimal AMOUNT = new BigDecimal("300000.00");
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");

    private ReadMassagePort readPort;
    private WriteMassagePort writePort;
    private BookingDirectory bookingDirectory;
    private BookingProvisioning bookingProvisioning;
    private MassagePaymentProvisioningService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadMassagePort.class);
        writePort = mock(WriteMassagePort.class);
        bookingDirectory = mock(BookingDirectory.class);
        bookingProvisioning = mock(BookingProvisioning.class);
        service = new MassagePaymentProvisioningService(
                readPort,
                writePort,
                bookingDirectory,
                bookingProvisioning,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );
        when(readPort.findBookingByBookingId(BOOKING_ID))
                .thenReturn(Optional.of(ownedBooking(ORDER_ID)));
    }

    @Test
    void paidCallbackConfirmsTheClaimedBookingOnce() {
        when(bookingDirectory.findPaymentRefById(BOOKING_ID))
                .thenReturn(Optional.of(paymentRef("PENDING_PAYMENT")));
        when(bookingProvisioning.confirmAfterPayment(BOOKING_ID))
                .thenReturn(new BookingRef(BOOKING_ID, "BKG-000020", "CONFIRMED"));

        MassagePaidBookingRef result = service.activatePaidBooking(
                BOOKING_ID,
                ORDER_ID,
                AMOUNT,
                "vnd"
        );

        assertEquals("CONFIRMED", result.status());
        verify(bookingProvisioning).confirmAfterPayment(BOOKING_ID);
    }

    @Test
    void callbackReplayNeverConfirmsAgainOrTouchesFreeQuota() {
        when(bookingDirectory.findPaymentRefById(BOOKING_ID))
                .thenReturn(Optional.of(paymentRef("CONFIRMED")));

        service.activatePaidBooking(BOOKING_ID, ORDER_ID, AMOUNT, "VND");
        service.activatePaidBooking(BOOKING_ID, ORDER_ID, AMOUNT, "VND");

        verify(bookingProvisioning, never()).confirmAfterPayment(anyLong());
        verify(writePort, never()).consumeFreeQuota(anyLong());
        verify(writePort, never()).restoreFreeQuota(anyLong(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void callbackReplayRejectsInconsistentConfirmedState() {
        when(bookingDirectory.findPaymentRefById(BOOKING_ID))
                .thenReturn(Optional.of(new BookingPaymentRef(
                        BOOKING_ID,
                        "BKG-000020",
                        "MASSAGE",
                        2L,
                        3L,
                        "CONFIRMED",
                        "PENDING_PAYMENT",
                        NOW.plusMinutes(15),
                        "HELD"
                )));

        assertThrows(
                DomainException.class,
                () -> service.activatePaidBooking(BOOKING_ID, ORDER_ID, AMOUNT, "VND")
        );

        verify(bookingProvisioning, never()).confirmAfterPayment(anyLong());
    }

    @Test
    void expiredPaymentHoldCannotConfirmBooking() {
        when(bookingDirectory.findPaymentRefById(BOOKING_ID))
                .thenReturn(Optional.of(new BookingPaymentRef(
                        BOOKING_ID,
                        "BKG-000020",
                        "MASSAGE",
                        2L,
                        3L,
                        "PENDING_PAYMENT",
                        "PENDING_PAYMENT",
                        NOW,
                        "HELD"
                )));

        assertThrows(
                DomainException.class,
                () -> service.activatePaidBooking(BOOKING_ID, ORDER_ID, AMOUNT, "VND")
        );

        verify(bookingProvisioning, never()).confirmAfterPayment(anyLong());
    }

    @Test
    void freeBookingCannotBeActivatedByPayment() {
        when(readPort.findBookingByBookingId(BOOKING_ID))
                .thenReturn(Optional.of(freeBooking()));

        assertThrows(
                DomainException.class,
                () -> service.activatePaidBooking(BOOKING_ID, ORDER_ID, AMOUNT, "VND")
        );

        verify(bookingProvisioning, never()).confirmAfterPayment(anyLong());
    }

    @Test
    void secondOrderCannotClaimTheSameBooking() {
        when(writePort.claimPaymentOrder(BOOKING_ID, ORDER_ID)).thenReturn(0);

        assertThrows(
                DomainException.class,
                () -> service.claimPaymentOrder(BOOKING_ID, ORDER_ID)
        );
    }

    private static BookingPaymentRef paymentRef(String status) {
        return new BookingPaymentRef(
                BOOKING_ID,
                "BKG-000020",
                "MASSAGE",
                2L,
                3L,
                status,
                "CONFIRMED".equals(status) ? "PAID" : "PENDING_PAYMENT",
                NOW.plusMinutes(15),
                "CONFIRMED".equals(status) ? "CONSUMED" : "HELD"
        );
    }

    private static ReadMassagePort.MassageBookingSource ownedBooking(Long orderId) {
        return new ReadMassagePort.MassageBookingSource(
                30L,
                BOOKING_ID,
                5L,
                6L,
                7L,
                false,
                AMOUNT,
                null,
                null,
                orderId,
                "VND",
                NOW
        );
    }

    private static ReadMassagePort.MassageBookingSource freeBooking() {
        return new ReadMassagePort.MassageBookingSource(
                30L,
                BOOKING_ID,
                5L,
                6L,
                7L,
                true,
                BigDecimal.ZERO,
                8L,
                null,
                null,
                "VND",
                NOW
        );
    }
}
