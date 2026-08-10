package com.gym.massage.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchRef;
import com.gym.massage.application.command.CancelMassageBookingCommand;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingCancellationDetail;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MassageBookingCancellationServiceTests {
    private static final BranchRef BRANCH = new BranchRef(
            2L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final BookingScheduleRef BOOKING = new BookingScheduleRef(
            10L,
            "BKG-000010",
            "MASSAGE",
            3L,
            BRANCH.id(),
            OffsetDateTime.parse("2026-08-10T09:00:00+07:00"),
            OffsetDateTime.parse("2026-08-10T10:00:00+07:00"),
            "CONFIRMED"
    );

    private MassageOwnedBookingSupport support;
    private WriteMassagePort writePort;
    private BookingOwnedLifecycle bookingLifecycle;
    private MassageBookingCancellationService service;

    @BeforeEach
    void setUp() {
        support = mock(MassageOwnedBookingSupport.class);
        writePort = mock(WriteMassagePort.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        service = new MassageBookingCancellationService(
                support,
                writePort,
                bookingLifecycle,
                authorizationService,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );

        when(support.requireOwned(BOOKING.code())).thenReturn(owned(true));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(90L, 91L, "STF-ADMIN", "Admin"));
    }

    @Test
    void validCancellationRestoresTheConsumedFreeSessionOnce() {
        when(bookingLifecycle.cancel(any())).thenReturn(new BookingCancellationRef(
                BOOKING.id(),
                BOOKING.code(),
                "CANCELLED",
                true,
                false,
                true
        ));
        when(writePort.restoreFreeQuota(anyLong(), any()))
                .thenReturn(new WriteMassagePort.QuotaRestoreResult(1, 1));

        MassageBookingCancellationDetail result = service.handle(command());

        assertTrue(result.freeQuotaRestored());
        verify(writePort).restoreFreeQuota(anyLong(), any());
    }

    @Test
    void cancellationAfterRestorationDeadlineDoesNotRestoreTheFreeSession() {
        when(bookingLifecycle.cancel(any())).thenReturn(new BookingCancellationRef(
                BOOKING.id(),
                BOOKING.code(),
                "CANCELLED",
                false,
                false,
                false
        ));

        MassageBookingCancellationDetail result = service.handle(command());

        verify(writePort, never()).restoreFreeQuota(anyLong(), any());
        org.junit.jupiter.api.Assertions.assertFalse(result.freeQuotaRestored());
    }

    private static MassageOwnedBookingSupport.OwnedMassageBooking owned(boolean free) {
        ReadMassagePort.MassageBookingSource owned =
                new ReadMassagePort.MassageBookingSource(
                        20L,
                        BOOKING.id(),
                        30L,
                        40L,
                        50L,
                        free,
                        free ? BigDecimal.ZERO : new BigDecimal("300000"),
                        free ? 60L : null,
                        null,
                        null,
                        "VND",
                        BOOKING.startTime().minusDays(1)
                );
        ReadMassagePort.MassageRoomSource room =
                new ReadMassagePort.MassageRoomSource(
                        owned.roomId(),
                        "MSR-000001",
                        BRANCH.id(),
                        70L,
                        "Massage Room",
                        MassageRoomStatus.AVAILABLE,
                        BOOKING.startTime().minusDays(1),
                        BOOKING.startTime().minusDays(1)
                );
        return new MassageOwnedBookingSupport.OwnedMassageBooking(
                BOOKING,
                owned,
                room,
                BRANCH
        );
    }

    private static CancelMassageBookingCommand command() {
        return CancelMassageBookingCommand.from(
                BOOKING.code(),
                "MEMBER",
                "Changed plans",
                "subject"
        );
    }
}
