package com.gym.groupclass.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingInterruptionRecovery;
import com.gym.booking.api.BookingInterruptionRef;
import com.gym.booking.api.GroupBookingInterruption;
import com.gym.booking.api.GroupBookingInterruptionResult;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.api.GroupClassIncidentRef;
import com.gym.groupclass.application.command.InterruptClassSessionCommand;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassSessionInterruptionServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-12T09:00:00Z");
    private static final BranchRef BRANCH = new BranchRef(3, "HCM-01", "Branch", true);
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            7, 70, "STF-000007", "Receptionist"
    );

    private ReadGroupClassPort readPort;
    private WriteGroupClassPort writePort;
    private GroupBookingInterruption bookingInterruption;
    private BookingInterruptionRecovery bookingRecovery;
    private ClassBookingCancellationService cancellationService;
    private ClassSessionInterruptionService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadGroupClassPort.class);
        writePort = mock(WriteGroupClassPort.class);
        bookingInterruption = mock(GroupBookingInterruption.class);
        bookingRecovery = mock(BookingInterruptionRecovery.class);
        cancellationService = mock(ClassBookingCancellationService.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        when(branches.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(authorization.requireBranchPermission(
                "staff-sub", BRANCH.code(), SecurityPermission.CLASS_SESSION_INTERRUPT
        )).thenReturn(ACTOR);
        service = new ClassSessionInterruptionService(
                readPort,
                writePort,
                bookingInterruption,
                bookingRecovery,
                cancellationService,
                branches,
                authorization,
                mock(AuditRecorder.class),
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-12T09:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void createsExactlyOneInterruptionPerCheckedInBookingAndCancelsUnarrived() {
        var session = session(ClassSessionStatus.ONGOING);
        var incident = incident();
        when(readPort.lockSessionByCode("GCS-000001")).thenReturn(Optional.of(session));
        when(writePort.insertIncident(any())).thenReturn(Optional.of(
                new WriteGroupClassPort.InsertedClassIncident(11, "GCI-000001")
        ));
        when(readPort.findIncidentByCode("GCI-000001")).thenReturn(Optional.of(incident));
        when(readPort.listClassBookingsBySessionId(session.id())).thenReturn(List.of(
                classBooking(101, 1001),
                classBooking(102, 1002),
                classBooking(103, 1003)
        ));
        when(bookingInterruption.interrupt(any())).thenReturn(
                new GroupBookingInterruptionResult(
                        List.of(interruption(1001), interruption(1002)),
                        1
                )
        );
        when(cancellationService.cancelUnarrivedAfterIncident(
                eq(session), eq(ACTOR), eq(java.util.Set.of(1001L, 1002L))
        )).thenReturn(1);
        when(writePort.abortSession(session.code())).thenReturn(1);

        var result = service.handle(command());

        assertEquals(2, result.affectedBookings());
        assertEquals(1, result.cancelledUnarrivedBookings());
        assertEquals(false, result.replayed());
        verify(bookingInterruption).interrupt(any());
        verify(writePort).abortSession("GCS-000001");
    }

    @Test
    void repeatedClickReturnsExistingIncidentWithoutCreatingAnotherBatch() {
        var session = session(ClassSessionStatus.ABORTED);
        var incident = incident();
        when(readPort.lockSessionByCode("GCS-000001")).thenReturn(Optional.of(session));
        when(writePort.insertIncident(any())).thenReturn(Optional.empty());
        when(readPort.findIncidentBySessionId(session.id())).thenReturn(Optional.of(incident));
        when(bookingRecovery.findByGroupIncidentCode("GCI-000001"))
                .thenReturn(List.of(mock(com.gym.booking.api.BookingInterruptionRecoveryRef.class)));

        var result = service.handle(command());

        assertEquals(true, result.replayed());
        assertEquals(1, result.affectedBookings());
        verify(bookingInterruption, never()).interrupt(any());
        verify(writePort, never()).abortSession(any());
    }

    private static InterruptClassSessionCommand command() {
        return InterruptClassSessionCommand.from(
                "GCS-000001", "FACILITY_INCIDENT", "staff-sub"
        );
    }

    private static ReadGroupClassPort.ClassSessionSource session(ClassSessionStatus status) {
        return new ReadGroupClassPort.ClassSessionSource(
                10, "GCS-000001", 20, "GCT-1", "Yoga", BRANCH.id(),
                30, 40, NOW.minusHours(1), NOW.plusHours(1), 20, 3,
                status, NOW.minusDays(1), NOW.minusDays(1)
        );
    }

    private static GroupClassIncidentRef incident() {
        return new GroupClassIncidentRef(
                11, "GCI-000001", 10, "GCS-000001", BRANCH.id(),
                "FACILITY_INCIDENT", ACTOR.id(), NOW
        );
    }

    private static ReadGroupClassPort.ClassBookingSource classBooking(long id, long bookingId) {
        return new ReadGroupClassPort.ClassBookingSource(
                id, bookingId, 10, "GCS-000001", id, 99L,
                "GCP-1", null, NOW.minusDays(1)
        );
    }

    private static BookingInterruptionRef interruption(long bookingId) {
        return new BookingInterruptionRef(
                "INT-" + bookingId, bookingId, "BKG-" + bookingId, "ABORTED",
                "REFUND_PENDING", "PENDING_APPROVAL", true, false, true
        );
    }
}
