package com.gym.pt.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CancelPtBookingCommand;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingCancellationDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PtBookingCancellationServiceTests {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-10T02:00:00Z"),
            ZoneOffset.UTC
    );
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final BookingScheduleRef BOOKING = new BookingScheduleRef(
            10L,
            "BKG-000001",
            "PT",
            20L,
            30L,
            NOW.plusDays(2),
            NOW.plusDays(2).plusMinutes(90),
            "CONFIRMED"
    );
    private static final BranchRef BRANCH = new BranchRef(
            BOOKING.branchId(),
            "BR-PT",
            "PT Branch",
            true
    );
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            40L,
            50L,
            "STF-ADMIN",
            "Admin"
    );
    private static final ReadPtPort.PtBookingSource PT_BOOKING = new ReadPtPort.PtBookingSource(
            60L,
            BOOKING.id(),
            70L,
            "PTR-000001",
            80L,
            "PTT-000001",
            "Standard",
            90L,
            "PTP-000001",
            BOOKING.memberId(),
            null,
            null,
            NOW.minusDays(1)
    );

    private WritePtPort writePort;
    private BookingOwnedLifecycle bookingLifecycle;
    private PtBookingCancellationService service;

    @BeforeEach
    void setUp() {
        ReadPtPort readPort = mock(ReadPtPort.class);
        writePort = mock(WritePtPort.class);
        BookingDirectory bookingDirectory = mock(BookingDirectory.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new PtBookingCancellationService(
                readPort,
                writePort,
                bookingDirectory,
                bookingLifecycle,
                branchDirectory,
                authorizationService,
                outboxRecorder,
                CLOCK
        );

        when(bookingDirectory.findScheduleByCode(BOOKING.code()))
                .thenReturn(Optional.of(BOOKING));
        when(readPort.findPtBookingByBookingId(BOOKING.id()))
                .thenReturn(Optional.of(PT_BOOKING));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(ACTOR);
    }

    @Test
    void eligibleCancellationClaimsThenRestoresExactlyOneSession() {
        when(bookingLifecycle.cancel(any())).thenReturn(cancelled(true));
        when(writePort.claimEntitlementRestoration(BOOKING.id(), NOW)).thenReturn(1);
        when(writePort.restoreSessionPass(PT_BOOKING.ptSessionPassId(), NOW)).thenReturn(1);

        PtBookingCancellationDetail result = service.handle(memberCancellation());

        assertTrue(result.entitlementRestored());
        InOrder order = inOrder(bookingLifecycle, writePort);
        order.verify(bookingLifecycle).cancel(any());
        order.verify(writePort).claimEntitlementRestoration(BOOKING.id(), NOW);
        order.verify(writePort).restoreSessionPass(PT_BOOKING.ptSessionPassId(), NOW);
    }

    @Test
    void ineligibleCancellationConsumesSessionWithoutRestoration() {
        when(bookingLifecycle.cancel(any())).thenReturn(cancelled(false));

        PtBookingCancellationDetail result = service.handle(memberCancellation());

        assertFalse(result.entitlementRestored());
        verify(writePort, never()).claimEntitlementRestoration(anyLong(), any());
        verify(writePort, never()).restoreSessionPass(anyLong(), any());
    }

    private static CancelPtBookingCommand memberCancellation() {
        return CancelPtBookingCommand.from(
                BOOKING.code(),
                CancelPtBookingCommand.CancellationOrigin.MEMBER,
                "Member changed schedule",
                "subject"
        );
    }

    private static BookingCancellationRef cancelled(boolean restorationEligible) {
        return new BookingCancellationRef(
                BOOKING.id(),
                BOOKING.code(),
                "CANCELLED",
                restorationEligible,
                false,
                restorationEligible
        );
    }
}
