package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedBatchCompletionRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.groupclass.application.command.CreateClassSessionCommand;
import com.gym.groupclass.application.command.ClassSessionActionCommand;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.argThat;

class ClassSessionCommandServiceTests {
    private static final BranchRef BRANCH = new BranchRef(
            2L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final BranchRoomRef ROOM = new BranchRoomRef(
            3L,
            BRANCH.id(),
            BRANCH.code(),
            "ROOM-01",
            "Class Room 1",
            "CLASS_ROOM",
            "AVAILABLE",
            30
    );
    private static final ReadGroupClassPort.ClassTypeSource CLASS_TYPE =
            new ReadGroupClassPort.ClassTypeSource(
                    4L,
                    "GCT-000001",
                    "Yoga",
                    null,
                    null,
                    null
            );
    private static final RoleRef INSTRUCTOR_ROLE = new RoleRef(
            5L,
            "CLASS_INSTRUCTOR",
            "Class Instructor",
            "BRANCH"
    );
    private static final StaffRef INSTRUCTOR = new StaffRef(
            6L,
            "STF-001",
            "Instructor"
    );

    private ReadGroupClassPort readPort;
    private WriteGroupClassPort writePort;
    private BranchDirectory branchDirectory;
    private BranchRoomDirectory roomDirectory;
    private StaffDirectory staffDirectory;
    private RoleDirectory roleDirectory;
    private BookingDirectory bookingDirectory;
    private BookingOwnedLifecycle bookingLifecycle;
    private ClassSessionCommandService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadGroupClassPort.class);
        writePort = mock(WriteGroupClassPort.class);
        branchDirectory = mock(BranchDirectory.class);
        roomDirectory = mock(BranchRoomDirectory.class);
        staffDirectory = mock(StaffDirectory.class);
        roleDirectory = mock(RoleDirectory.class);
        bookingDirectory = mock(BookingDirectory.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        ClassSessionDetailAssembler assembler = mock(ClassSessionDetailAssembler.class);
        ClassBookingCancellationService bookingCancellationService =
                mock(ClassBookingCancellationService.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new ClassSessionCommandService(
                readPort,
                writePort,
                branchDirectory,
                roomDirectory,
                staffDirectory,
                roleDirectory,
                authorizationService,
                assembler,
                bookingCancellationService,
                bookingDirectory,
                bookingLifecycle,
                outboxRecorder,
                Clock.fixed(Instant.parse("2026-08-06T03:00:00Z"), ZoneOffset.UTC)
        );

        when(branchDirectory.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(7L, 8L, "STF-ADMIN", "Admin"));
        when(readPort.findTypeByCode(CLASS_TYPE.code())).thenReturn(Optional.of(CLASS_TYPE));
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), ROOM.code()))
                .thenReturn(Optional.of(ROOM));
        when(roleDirectory.findRefByCode(INSTRUCTOR_ROLE.code()))
                .thenReturn(Optional.of(INSTRUCTOR_ROLE));
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                INSTRUCTOR.employeeCode(),
                BRANCH.id(),
                INSTRUCTOR_ROLE.id()
        )).thenReturn(Optional.of(INSTRUCTOR));
    }

    @Test
    void rejectsAResourceThatIsNotAClassRoom() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), ROOM.code()))
                .thenReturn(Optional.of(new BranchRoomRef(
                        ROOM.id(),
                        ROOM.branchId(),
                        ROOM.branchCode(),
                        ROOM.code(),
                        ROOM.name(),
                        "PRIVATE_ROOM",
                        ROOM.status(),
                        ROOM.capacity()
                )));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command())
        );

        assertEquals("Room is not a CLASS_ROOM: ROOM-01", exception.getMessage());
        verify(writePort, never()).insertSession(any());
    }

    @Test
    void rejectsAnUnavailableClassRoom() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), ROOM.code()))
                .thenReturn(Optional.of(new BranchRoomRef(
                        ROOM.id(),
                        ROOM.branchId(),
                        ROOM.branchCode(),
                        ROOM.code(),
                        ROOM.name(),
                        ROOM.roomType(),
                        "MAINTENANCE",
                        ROOM.capacity()
                )));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command())
        );

        assertEquals("Class room is not available: ROOM-01", exception.getMessage());
        verify(writePort, never()).insertSession(any());
    }

    @Test
    void allowsClassRoomWithoutDeclaredCapacity() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), ROOM.code()))
                .thenReturn(Optional.of(roomWithCapacity(null)));
        stubSuccessfulInsert();

        service.handle(command(20));

        verify(writePort).insertSession(any());
    }

    @Test
    void allowsClassWithinDeclaredRoomCapacity() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), ROOM.code()))
                .thenReturn(Optional.of(roomWithCapacity(20)));
        stubSuccessfulInsert();

        service.handle(command(20));

        verify(writePort).insertSession(any());
    }

    @Test
    void rejectsClassAboveDeclaredRoomCapacity() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), ROOM.code()))
                .thenReturn(Optional.of(roomWithCapacity(20)));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command(30))
        );

        assertEquals(
                "Class capacity 30 exceeds declared room capacity 20 for room ROOM-01. "
                        + "Update the room capacity if the room really holds more.",
                exception.getMessage()
        );
        verify(writePort, never()).insertSession(any());
    }

    @Test
    void rejectsStaffWithoutAnActiveInstructorAssignmentAtTheBranch() {
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                any(),
                anyLong(),
                anyLong()
        )).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command())
        );

        assertEquals(
                "Instructor is not active with CLASS_INSTRUCTOR assignment at branch: STF-001",
                exception.getMessage()
        );
        verify(writePort, never()).insertSession(any());
    }

    @Test
    void translatesRoomOverlap() {
        when(writePort.insertSession(any()))
                .thenThrow(constraintViolation("ex_class_room"));

        DomainException roomConflict = assertThrows(
                DomainException.class,
                () -> service.handle(command())
        );
        assertEquals(
                "Class room already has an overlapping session",
                roomConflict.getMessage()
        );
    }

    @Test
    void translatesInstructorOverlap() {
        when(writePort.insertSession(any()))
                .thenThrow(constraintViolation("ex_class_instructor"));

        DomainException instructorConflict = assertThrows(
                DomainException.class,
                () -> service.handle(command())
        );
        assertEquals(
                "Instructor already has an overlapping class session",
                instructorConflict.getMessage()
        );
    }

    @Test
    void doesNotMaskAnUnknownDatabaseConstraint() {
        DataIntegrityViolationException violation = constraintViolation("unknown_constraint");
        when(writePort.insertSession(any())).thenThrow(violation);

        DataIntegrityViolationException thrown = assertThrows(
                DataIntegrityViolationException.class,
                () -> service.handle(command())
        );

        assertSame(violation, thrown);
    }

    @Test
    void completesOnlyCheckedInBookingsWithTheSession() {
        ReadGroupClassPort.ClassSessionSource ongoing = session(ClassSessionStatus.ONGOING);
        when(readPort.findSessionByCode(ongoing.code()))
                .thenReturn(Optional.of(ongoing), Optional.of(session(ClassSessionStatus.COMPLETED)));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(readPort.listClassBookingsBySessionId(ongoing.id())).thenReturn(List.of(
                classBooking(20L),
                classBooking(21L)
        ));
        when(bookingDirectory.findRefsByIds(any())).thenReturn(List.of(
                new BookingRef(20L, "BKG-CHECKED-IN", "CHECKED_IN"),
                new BookingRef(21L, "BKG-CONFIRMED", "CONFIRMED")
        ));
        when(bookingLifecycle.completeCheckedInBatch(any())).thenReturn(1);
        when(writePort.completeSession(ongoing.code())).thenReturn(1);

        service.complete(ClassSessionActionCommand.from(ongoing.code(), "subject"));

        verify(bookingLifecycle).completeCheckedInBatch(argThat(request ->
                request.bookingCodes().equals(List.of("BKG-CHECKED-IN"))
                        && request.expectedBookingType().equals("GROUP_CLASS")
                        && request.staffActorId() == 7L
        ));
        verify(writePort).completeSession(ongoing.code());
    }

    @Test
    void replaysCompletionForHistoricalCheckedInBookings() {
        ReadGroupClassPort.ClassSessionSource completed = session(ClassSessionStatus.COMPLETED);
        when(readPort.findSessionByCode(completed.code())).thenReturn(Optional.of(completed));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(readPort.listClassBookingsBySessionId(completed.id())).thenReturn(List.of(
                classBooking(20L)
        ));
        when(bookingDirectory.findRefsByIds(any())).thenReturn(List.of(
                new BookingRef(20L, "BKG-STALE", "CHECKED_IN")
        ));
        when(bookingLifecycle.completeCheckedInBatch(any())).thenReturn(1);

        service.complete(ClassSessionActionCommand.from(completed.code(), "subject"));

        verify(bookingLifecycle).completeCheckedInBatch(any(BookingOwnedBatchCompletionRequest.class));
        verify(writePort, never()).completeSession(any());
    }

    private static CreateClassSessionCommand command() {
        return command(20);
    }

    private static CreateClassSessionCommand command(int capacity) {
        return CreateClassSessionCommand.from(
                CLASS_TYPE.code(),
                BRANCH.code(),
                ROOM.code(),
                INSTRUCTOR.employeeCode(),
                "2026-08-10T10:00:00+07:00",
                "2026-08-10T11:00:00+07:00",
                capacity,
                "subject"
        );
    }

    private static BranchRoomRef roomWithCapacity(Integer capacity) {
        return new BranchRoomRef(
                ROOM.id(),
                ROOM.branchId(),
                ROOM.branchCode(),
                ROOM.code(),
                ROOM.name(),
                ROOM.roomType(),
                ROOM.status(),
                capacity
        );
    }

    private static ReadGroupClassPort.ClassSessionSource session(ClassSessionStatus status) {
        return new ReadGroupClassPort.ClassSessionSource(
                9L,
                "GCS-000001",
                CLASS_TYPE.id(),
                CLASS_TYPE.code(),
                CLASS_TYPE.name(),
                BRANCH.id(),
                ROOM.id(),
                INSTRUCTOR.id(),
                java.time.OffsetDateTime.parse("2026-08-10T10:00:00+07:00"),
                java.time.OffsetDateTime.parse("2026-08-10T11:00:00+07:00"),
                20,
                2,
                status,
                java.time.OffsetDateTime.parse("2026-08-01T10:00:00+07:00"),
                java.time.OffsetDateTime.parse("2026-08-01T10:00:00+07:00")
        );
    }

    private static ReadGroupClassPort.ClassBookingSource classBooking(long bookingId) {
        return new ReadGroupClassPort.ClassBookingSource(
                bookingId + 100,
                bookingId,
                9L,
                "GCS-000001",
                bookingId + 200,
                30L,
                "GCP-000001",
                null,
                java.time.OffsetDateTime.parse("2026-08-01T10:00:00+07:00")
        );
    }

    private void stubSuccessfulInsert() {
        CreateClassSessionCommand command = command();
        WriteGroupClassPort.InsertedClassSession inserted =
                new WriteGroupClassPort.InsertedClassSession(9L, "GCS-000001");
        when(writePort.insertSession(any())).thenReturn(inserted);
        when(readPort.findSessionByCode(inserted.code())).thenReturn(Optional.of(
                new ReadGroupClassPort.ClassSessionSource(
                        inserted.id(),
                        inserted.code(),
                        CLASS_TYPE.id(),
                        CLASS_TYPE.code(),
                        CLASS_TYPE.name(),
                        BRANCH.id(),
                        ROOM.id(),
                        INSTRUCTOR.id(),
                        command.period().startTime(),
                        command.period().endTime(),
                        command.capacity(),
                        0,
                        ClassSessionStatus.SCHEDULED,
                        command.period().startTime(),
                        command.period().startTime()
                )
        ));
    }

    private static DataIntegrityViolationException constraintViolation(String constraint) {
        return new DataIntegrityViolationException(
                "constraint violation",
                new SQLException(
                        "violates exclusion constraint \"" + constraint + "\"",
                        "23P01"
                )
        );
    }
}
