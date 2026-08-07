package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.CancelPrivateRoomBookingCommand;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingCancellationDetail;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.security.api.SecurityPermission;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrivateRoomBookingCancellationServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            3L,
            4L,
            "STF-000001",
            "Manager"
    );

    private PrivateRoomOwnedBookingSupport support;
    private ReadPrivateRoomPort readPort;
    private WritePrivateRoomPort writePort;
    private BookingOwnedLifecycle bookingLifecycle;
    private PrivateRoomBookingCancellationService service;

    @BeforeEach
    void setUp() {
        support = mock(PrivateRoomOwnedBookingSupport.class);
        readPort = mock(ReadPrivateRoomPort.class);
        writePort = mock(WritePrivateRoomPort.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        service = new PrivateRoomBookingCancellationService(
                support,
                readPort,
                writePort,
                bookingLifecycle,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );
        when(support.authorize(any(), any(), any(SecurityPermission.class)))
                .thenReturn(ACTOR);
    }

    @Test
    void eligibleCancellationRestoresTheExactQuotaRowOriginallyConsumed() {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = owned(
                "CONFIRMED"
        );
        when(support.requireOwned(owned.booking().code())).thenReturn(owned);
        when(bookingLifecycle.cancel(any())).thenReturn(new BookingCancellationRef(
                owned.booking().id(),
                owned.booking().code(),
                "CANCELLED",
                true,
                false,
                true
        ));
        when(writePort.restoreUsedQuota(owned.booking().id(), NOW))
                .thenReturn(new WritePrivateRoomPort.QuotaMoveResult(1, 1));

        PrivateRoomBookingCancellationDetail result = service.handle(command(
                owned.booking().code()
        ));

        assertTrue(result.quotaReleasedOrRestored());
        verify(writePort).restoreUsedQuota(owned.booking().id(), NOW);
    }

    @Test
    void cancellationWhileAwaitingPaymentReleasesHeldQuotaRegardlessOfTenHourRule() {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = owned(
                "PENDING_PAYMENT"
        );
        when(support.requireOwned(owned.booking().code())).thenReturn(owned);
        when(bookingLifecycle.cancel(any())).thenReturn(new BookingCancellationRef(
                owned.booking().id(),
                owned.booking().code(),
                "CANCELLED",
                false,
                false,
                false
        ));
        when(writePort.releaseHeldReservation(owned.booking().id(), NOW))
                .thenReturn(new WritePrivateRoomPort.QuotaMoveResult(1, 1));

        PrivateRoomBookingCancellationDetail result = service.handle(command(
                owned.booking().code()
        ));

        assertTrue(result.quotaReleasedOrRestored());
        verify(writePort).releaseHeldReservation(owned.booking().id(), NOW);
    }

    private static CancelPrivateRoomBookingCommand command(String bookingCode) {
        return CancelPrivateRoomBookingCommand.from(
                bookingCode,
                "MEMBER",
                "Changed plan",
                "subject"
        );
    }

    private static PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned(
            String status
    ) {
        BookingScheduleRef booking = new BookingScheduleRef(
                20L,
                "BKG-000001",
                "PRIVATE_ROOM",
                2L,
                1L,
                NOW.plusDays(1),
                NOW.plusDays(1).plusMinutes(120),
                status
        );
        ReadPrivateRoomPort.PrivateRoomBookingSource privateBooking =
                new ReadPrivateRoomPort.PrivateRoomBookingSource(
                        30L,
                        booking.id(),
                        5L,
                        booking.memberId(),
                        7L,
                        120,
                        60,
                        60,
                        new BigDecimal("300000"),
                        new BigDecimal("300000"),
                        "VND",
                        NOW.plusMinutes(15),
                        null,
                        null,
                        NOW
                );
        ReadPrivateRoomPort.PrivateRoomSource room =
                new ReadPrivateRoomPort.PrivateRoomSource(
                        5L,
                        "PRR-000001",
                        booking.branchId(),
                        6L,
                        "VIP Room",
                        4,
                        new BigDecimal("300000"),
                        "VND",
                        PrivateRoomStatus.AVAILABLE,
                        NOW,
                        NOW
                );
        return new PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking(
                booking,
                privateBooking,
                room,
                new BranchRef(booking.branchId(), "HCM-Q1", "District 1", true)
        );
    }
}
