package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.PtBookingActionCommand;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PtBookingLifecycleServiceTests {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-10T03:00:00Z"),
            ZoneOffset.UTC
    );
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final BookingScheduleRef BOOKING = new BookingScheduleRef(
            10L,
            "BKG-000001",
            "PT",
            20L,
            30L,
            NOW.minusMinutes(30),
            NOW.plusMinutes(60),
            "IN_PROGRESS"
    );
    private static final ReadPtPort.PtBookingSource PT_BOOKING =
            new ReadPtPort.PtBookingSource(
                    40L,
                    BOOKING.id(),
                    50L,
                    "PTR-000001",
                    60L,
                    "PTT-000001",
                    "Standard",
                    70L,
                    "PTP-000001",
                    BOOKING.memberId(),
                    null,
                    null,
                    NOW.minusDays(1)
            );

    private WritePtPort writePort;
    private BookingOwnedLifecycle bookingLifecycle;
    private PtBookingLifecycleService service;
    private PtBookingDetail detail;

    @BeforeEach
    void setUp() {
        ReadPtPort readPort = mock(ReadPtPort.class);
        writePort = mock(WritePtPort.class);
        BookingDirectory bookingDirectory = mock(BookingDirectory.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        PtBookingAssembler assembler = mock(PtBookingAssembler.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new PtBookingLifecycleService(
                readPort,
                writePort,
                bookingDirectory,
                bookingLifecycle,
                branchDirectory,
                authorizationService,
                assembler,
                outboxRecorder,
                CLOCK
        );

        when(bookingDirectory.findScheduleByCode(BOOKING.code()))
                .thenReturn(Optional.of(BOOKING));
        when(readPort.findPtBookingByBookingId(BOOKING.id()))
                .thenReturn(Optional.of(PT_BOOKING));
        when(branchDirectory.findRefById(BOOKING.branchId())).thenReturn(Optional.of(
                new BranchRef(BOOKING.branchId(), "BR-PT", "PT Branch", true)
        ));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(80L, 90L, "STF-ADMIN", "Admin"));
        detail = mock(PtBookingDetail.class);
        when(assembler.toDetail(BOOKING, PT_BOOKING)).thenReturn(detail);
    }

    @Test
    void completionWritesTrainerCompletionMarker() {
        when(bookingLifecycle.complete(any())).thenReturn(
                new BookingRef(BOOKING.id(), BOOKING.code(), "COMPLETED")
        );
        when(writePort.markCompletedByTrainer(BOOKING.id(), NOW)).thenReturn(1);

        PtBookingDetail result = service.complete(command());

        assertSame(detail, result);
        verify(writePort).markCompletedByTrainer(BOOKING.id(), NOW);
    }

    @Test
    void noShowNeverWritesTrainerCompletionMarker() {
        when(bookingLifecycle.markNoShow(any())).thenReturn(
                new BookingRef(BOOKING.id(), BOOKING.code(), "NO_SHOW")
        );

        PtBookingDetail result = service.markNoShow(command());

        assertSame(detail, result);
        verify(writePort, never()).markCompletedByTrainer(anyLong(), any());
    }

    private static PtBookingActionCommand command() {
        return PtBookingActionCommand.from(BOOKING.code(), "subject");
    }
}
