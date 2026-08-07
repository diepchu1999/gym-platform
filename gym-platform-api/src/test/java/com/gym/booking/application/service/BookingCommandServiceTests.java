package com.gym.booking.application.service;

import com.gym.booking.api.ConfirmedBookingRequest;
import com.gym.booking.application.command.CreateBookingCommand;
import com.gym.booking.application.port.in.BookingLifecycleAutomationUseCase;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingCommandServiceTests {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-04T03:00:00Z"),
            ZoneOffset.UTC
    );
    private static final BranchRef BRANCH = new BranchRef(2L, "HCM-Q1", "District 1", true);
    private static final MemberRef MEMBER = new MemberRef(
            3L,
            "MEM-001",
            "Test Member",
            "0900000000",
            2L,
            MemberStatus.ACTIVE
    );

    private WriteBookingPort writeBookingPort;
    private BookingLifecycleAutomationUseCase automation;
    private MemberDirectory memberDirectory;
    private BranchDirectory branchDirectory;
    private BranchAuthorizationService authorizationService;
    private OutboxRecorder outboxRecorder;
    private BookingCommandService service;

    @BeforeEach
    void setUp() {
        writeBookingPort = mock(WriteBookingPort.class);
        automation = mock(BookingLifecycleAutomationUseCase.class);
        memberDirectory = mock(MemberDirectory.class);
        branchDirectory = mock(BranchDirectory.class);
        authorizationService = mock(BranchAuthorizationService.class);
        outboxRecorder = mock(OutboxRecorder.class);
        service = new BookingCommandService(
                writeBookingPort,
                automation,
                memberDirectory,
                branchDirectory,
                authorizationService,
                outboxRecorder,
                CLOCK,
                Duration.ofMinutes(15),
                Duration.ofMinutes(1)
        );
    }

    @Test
    void translatesResourceOverlapWithoutRetryingInsert() {
        when(branchDirectory.findRefByCode("HCM-Q1")).thenReturn(Optional.of(BRANCH));
        when(memberDirectory.findRefByCode("MEM-001")).thenReturn(Optional.of(MEMBER));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(5L, 6L, "STF-001", "Staff"));
        when(writeBookingPort.insert(any())).thenReturn(new WriteBookingPort.InsertedBooking(
                10L,
                "BKG-000001",
                OffsetDateTime.now(CLOCK)
        ));
        doThrow(constraintViolation("ex_resource_overlap"))
                .when(writeBookingPort)
                .insertResourceSlots(anyLong(), any(), any());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(pendingCommand())
        );

        assertEquals(
                "Booking resource is already reserved for this period",
                exception.getMessage()
        );
        verify(writeBookingPort, times(1)).insert(any());
        verify(writeBookingPort, times(1)).insertResourceSlots(anyLong(), any(), any());
        verify(writeBookingPort, never()).insertEvent(any());
    }

    @Test
    void translatesMemberOverlapDuringConfirmedProvisioning() {
        when(memberDirectory.findRefById(MEMBER.id())).thenReturn(Optional.of(MEMBER));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(writeBookingPort.insert(any())).thenThrow(constraintViolation("ex_member_overlap"));

        ConfirmedBookingRequest request = new ConfirmedBookingRequest(
                "GROUP_CLASS",
                MEMBER.id(),
                BRANCH.id(),
                OffsetDateTime.parse("2026-08-05T10:00:00+07:00"),
                OffsetDateTime.parse("2026-08-05T11:00:00+07:00"),
                List.of(),
                "CLASS_SESSION",
                java.math.BigDecimal.ONE,
                5L
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.createConfirmedWithEntitlement(request)
        );

        assertEquals("Member already has an overlapping booking", exception.getMessage());
        verify(writeBookingPort, times(1)).insert(any());
        verify(writeBookingPort, never()).insertResourceSlots(anyLong(), any(), any());
    }

    @Test
    void recordsBookingCreatedOutboxAfterSuccessfulCreation() {
        when(branchDirectory.findRefByCode("HCM-Q1")).thenReturn(Optional.of(BRANCH));
        when(memberDirectory.findRefByCode("MEM-001")).thenReturn(Optional.of(MEMBER));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(5L, 6L, "STF-001", "Staff"));
        when(writeBookingPort.insert(any())).thenReturn(new WriteBookingPort.InsertedBooking(
                10L,
                "BKG-000001",
                OffsetDateTime.now(CLOCK)
        ));

        service.handle(pendingCommand());

        verify(outboxRecorder).record(
                eq("booking"),
                eq(10L),
                eq("BookingCreated"),
                any()
        );
    }

    private static CreateBookingCommand pendingCommand() {
        return CreateBookingCommand.from(
                "MEM-001",
                "HCM-Q1",
                "MASSAGE",
                "2026-08-05T10:00:00+07:00",
                "2026-08-05T11:30:00+07:00",
                List.of(new CreateBookingCommand.ResourceInput("MASSAGE_ROOM", 9L)),
                "subject"
        );
    }

    @Test
    void routesPrivateRoomCreationToTheOwningVerticalBeforeAnyLookup() {
        CreateBookingCommand command = CreateBookingCommand.from(
                "MEM-001",
                "HCM-Q1",
                "PRIVATE_ROOM",
                "2026-08-05T10:00:00+07:00",
                "2026-08-05T11:30:00+07:00",
                List.of(new CreateBookingCommand.ResourceInput("PRIVATE_ROOM", 9L)),
                "subject"
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command)
        );

        assertEquals(
                "PRIVATE_ROOM booking actions must use the private-room endpoints",
                exception.getMessage()
        );
        verify(branchDirectory, never()).findRefByCode(any());
        verify(writeBookingPort, never()).insert(any());
    }

    private static DataIntegrityViolationException constraintViolation(String constraint) {
        return new DataIntegrityViolationException(
                "constraint violation",
                new SQLException("violates exclusion constraint \"" + constraint + "\"", "23P01")
        );
    }
}
