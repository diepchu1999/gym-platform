package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.MarkClassAttendanceCommand;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.query.ListClassBookingsQuery;
import com.gym.groupclass.application.view.ClassBookingDetail;
import com.gym.groupclass.domain.ClassAttendanceStatus;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.BranchPermissionGrant;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassAttendanceServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse(
            "2026-08-06T10:00:00+07:00"
    );
    private static final BookingRef BOOKING = new BookingRef(
            10L,
            "BKG-000001",
            "CONFIRMED"
    );
    private static final BranchRef BRANCH = new BranchRef(2L, "HCM-Q1", "District 1", true);
    private static final RoleRef INSTRUCTOR_ROLE = new RoleRef(
            5L,
            "CLASS_INSTRUCTOR",
            "Class Instructor",
            "BRANCH"
    );
    private static final ReadGroupClassPort.ClassSessionSource SESSION = session();
    private static final ReadGroupClassPort.ClassBookingSource CLASS_BOOKING = classBooking();

    private ReadGroupClassPort readPort;
    private BookingOwnedLifecycle bookingLifecycle;
    private BranchAuthorizationService authorizationService;
    private ClassBookingDetailAssembler assembler;
    private ClassAttendanceService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadGroupClassPort.class);
        BookingDirectory bookingDirectory = mock(BookingDirectory.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        RoleDirectory roleDirectory = mock(RoleDirectory.class);
        authorizationService = mock(BranchAuthorizationService.class);
        assembler = mock(ClassBookingDetailAssembler.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new ClassAttendanceService(
                readPort,
                bookingDirectory,
                bookingLifecycle,
                branchDirectory,
                roleDirectory,
                authorizationService,
                assembler,
                outboxRecorder,
                Clock.fixed(Instant.parse("2026-08-06T03:00:00Z"), ZoneOffset.UTC)
        );

        when(bookingDirectory.findRefByCode(BOOKING.code())).thenReturn(Optional.of(BOOKING));
        when(readPort.findClassBookingByBookingId(BOOKING.id()))
                .thenReturn(Optional.of(CLASS_BOOKING));
        when(readPort.findSessionByCode(SESSION.code())).thenReturn(Optional.of(SESSION));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(roleDirectory.findRefByCode(INSTRUCTOR_ROLE.code()))
                .thenReturn(Optional.of(INSTRUCTOR_ROLE));
        when(bookingLifecycle.checkIn(any())).thenReturn(
                new BookingRef(BOOKING.id(), BOOKING.code(), "CHECKED_IN")
        );
        when(bookingLifecycle.markNoShow(any())).thenReturn(
                new BookingRef(BOOKING.id(), BOOKING.code(), "NO_SHOW")
        );
        when(assembler.toDetail(CLASS_BOOKING)).thenReturn(detail());
    }

    @Test
    void instructorOnlyGrantCannotMarkAnotherInstructorsSession() {
        StaffPrincipalRef anotherInstructor = new StaffPrincipalRef(
                90L,
                91L,
                "STF-OTHER",
                "Other Instructor"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(
                        anotherInstructor,
                        Set.of(INSTRUCTOR_ROLE.id())
                ));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(checkInCommand())
        );

        assertEquals(
                "Class instructors may manage attendance only for their own sessions",
                exception.getMessage()
        );
        verify(bookingLifecycle, never()).checkIn(any());
    }

    @Test
    void instructorOnlyGrantCanMarkTheirOwnSession() {
        StaffPrincipalRef owner = new StaffPrincipalRef(
                SESSION.instructorId(),
                91L,
                "STF-INSTRUCTOR",
                "Instructor"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(owner, Set.of(INSTRUCTOR_ROLE.id())));

        ClassBookingDetail result = service.handle(checkInCommand());

        assertEquals(ClassAttendanceStatus.ATTENDED, result.attendanceStatus());
        verify(bookingLifecycle).checkIn(any());
    }

    @Test
    void nonInstructorGrantCanManageAttendanceAcrossTheBranch() {
        StaffPrincipalRef manager = new StaffPrincipalRef(
                100L,
                101L,
                "STF-MANAGER",
                "Manager"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(manager, Set.of(999L)));

        service.handle(MarkClassAttendanceCommand.from(
                BOOKING.code(),
                "NO_SHOW",
                "subject"
        ));

        verify(bookingLifecycle).markNoShow(any());
    }

    @Test
    void rosterUsesTheBatchAssembler() {
        StaffPrincipalRef manager = new StaffPrincipalRef(
                100L,
                101L,
                "STF-MANAGER",
                "Manager"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(manager, Set.of(999L)));
        when(readPort.listClassBookingsBySessionId(SESSION.id()))
                .thenReturn(List.of(CLASS_BOOKING));
        when(assembler.toDetails(List.of(CLASS_BOOKING))).thenReturn(List.of(detail()));

        List<ClassBookingDetail> result = service.handle(
                ListClassBookingsQuery.from(SESSION.code(), "subject")
        );

        assertEquals(1, result.size());
        verify(assembler).toDetails(List.of(CLASS_BOOKING));
    }

    private static MarkClassAttendanceCommand checkInCommand() {
        return MarkClassAttendanceCommand.from(
                BOOKING.code(),
                "CHECK_IN",
                "subject"
        );
    }

    private static ClassBookingDetail detail() {
        return new ClassBookingDetail(
                BOOKING.code(),
                SESSION.code(),
                "MEM-001",
                "Member",
                "GCP-000001",
                "CLASS_PASS",
                ClassAttendanceStatus.ATTENDED,
                null,
                NOW.minusDays(1)
        );
    }

    private static ReadGroupClassPort.ClassBookingSource classBooking() {
        return new ReadGroupClassPort.ClassBookingSource(
                20L,
                BOOKING.id(),
                SESSION.id(),
                SESSION.code(),
                30L,
                40L,
                "GCP-000001",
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
