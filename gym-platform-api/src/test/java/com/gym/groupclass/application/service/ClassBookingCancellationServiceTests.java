package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.CancelClassBookingCommand;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassBookingCancellationDetail;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.messaging.api.OutboxRecorder;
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

class ClassBookingCancellationServiceTests {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-06T03:00:00Z"),
            ZoneOffset.UTC
    );
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final BookingRef BOOKING = new BookingRef(
            10L,
            "BKG-000001",
            "CONFIRMED"
    );
    private static final BranchRef BRANCH = new BranchRef(2L, "HCM-Q1", "District 1", true);
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            3L,
            4L,
            "STF-ADMIN",
            "Admin"
    );
    private static final ReadGroupClassPort.ClassSessionSource SESSION = session();

    private ReadGroupClassPort readPort;
    private WriteGroupClassPort writePort;
    private BookingOwnedLifecycle bookingLifecycle;
    private ClassBookingCancellationService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadGroupClassPort.class);
        writePort = mock(WriteGroupClassPort.class);
        BookingDirectory bookingDirectory = mock(BookingDirectory.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new ClassBookingCancellationService(
                readPort,
                writePort,
                bookingDirectory,
                bookingLifecycle,
                branchDirectory,
                authorizationService,
                outboxRecorder,
                CLOCK
        );

        when(bookingDirectory.findRefByCode(BOOKING.code())).thenReturn(Optional.of(BOOKING));
        when(readPort.findSessionByCode(SESSION.code())).thenReturn(Optional.of(SESSION));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(ACTOR);
        when(writePort.decrementSessionBookingCount(SESSION.id())).thenReturn(1);
    }

    @Test
    void validPassCancellationRestoresBeforeReleasingCapacity() {
        long passId = 20L;
        when(readPort.findClassBookingByBookingId(BOOKING.id())).thenReturn(Optional.of(
                classBooking(passId, "GCP-000001")
        ));
        when(bookingLifecycle.cancel(any())).thenReturn(cancelled(true));
        when(writePort.claimEntitlementRestoration(BOOKING.id(), NOW)).thenReturn(1);
        when(writePort.restoreClassPass(passId, NOW)).thenReturn(1);

        ClassBookingCancellationDetail result = service.handle(memberCancellation());

        assertTrue(result.entitlementRestored());
        InOrder order = inOrder(bookingLifecycle, writePort);
        order.verify(bookingLifecycle).cancel(any());
        order.verify(writePort).claimEntitlementRestoration(BOOKING.id(), NOW);
        order.verify(writePort).restoreClassPass(passId, NOW);
        order.verify(writePort).decrementSessionBookingCount(SESSION.id());
    }

    @Test
    void lateMemberCancellationConsumesTheSessionButReleasesCapacity() {
        long passId = 20L;
        when(readPort.findClassBookingByBookingId(BOOKING.id())).thenReturn(Optional.of(
                classBooking(passId, "GCP-000001")
        ));
        when(bookingLifecycle.cancel(any())).thenReturn(cancelled(false));

        ClassBookingCancellationDetail result = service.handle(memberCancellation());

        assertFalse(result.entitlementRestored());
        verify(writePort, never()).claimEntitlementRestoration(anyLong(), any());
        verify(writePort, never()).restoreClassPass(anyLong(), any());
        verify(writePort).decrementSessionBookingCount(SESSION.id());
    }

    @Test
    void validTrialCancellationReopensTheTrialEntitlementWithoutAPassUpdate() {
        when(readPort.findClassBookingByBookingId(BOOKING.id())).thenReturn(Optional.of(
                classBooking(null, null)
        ));
        when(bookingLifecycle.cancel(any())).thenReturn(cancelled(true));
        when(writePort.claimEntitlementRestoration(BOOKING.id(), NOW)).thenReturn(1);

        ClassBookingCancellationDetail result = service.handle(memberCancellation());

        assertTrue(result.entitlementRestored());
        verify(writePort).claimEntitlementRestoration(BOOKING.id(), NOW);
        verify(writePort, never()).restoreClassPass(anyLong(), any());
        verify(writePort).decrementSessionBookingCount(SESSION.id());
    }

    private static CancelClassBookingCommand memberCancellation() {
        return CancelClassBookingCommand.from(
                BOOKING.code(),
                "Member changed schedule",
                CancelClassBookingCommand.CancellationOrigin.MEMBER,
                "subject"
        );
    }

    private static BookingCancellationRef cancelled(boolean restoreQuota) {
        return new BookingCancellationRef(
                BOOKING.id(),
                BOOKING.code(),
                "CANCELLED",
                restoreQuota,
                false,
                restoreQuota
        );
    }

    private static ReadGroupClassPort.ClassBookingSource classBooking(
            Long passId,
            String passCode
    ) {
        return new ReadGroupClassPort.ClassBookingSource(
                30L,
                BOOKING.id(),
                SESSION.id(),
                SESSION.code(),
                40L,
                passId,
                passCode,
                null,
                NOW.minusDays(1)
        );
    }

    private static ReadGroupClassPort.ClassSessionSource session() {
        return new ReadGroupClassPort.ClassSessionSource(
                50L,
                "GCS-000001",
                60L,
                "GCT-000001",
                "Yoga",
                BRANCH.id(),
                70L,
                80L,
                NOW.plusDays(2),
                NOW.plusDays(2).plusHours(1),
                20,
                1,
                ClassSessionStatus.OPEN_FOR_BOOKING,
                NOW.minusDays(2),
                NOW.minusDays(2)
        );
    }
}
