package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.pt.application.port.out.ReadPtPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PtRatingDirectoryServiceTests {
    private static final OffsetDateTime COMPLETED_AT = OffsetDateTime.parse(
            "2026-08-10T03:00:00Z"
    );
    private static final BookingScheduleRef COMPLETED_BOOKING = new BookingScheduleRef(
            10L,
            "BKG-PT-RATING",
            "PT",
            20L,
            30L,
            COMPLETED_AT.minusHours(2),
            COMPLETED_AT.minusMinutes(30),
            "COMPLETED"
    );
    private static final ReadPtPort.PtBookingSource PT_BOOKING =
            new ReadPtPort.PtBookingSource(
                    40L,
                    COMPLETED_BOOKING.id(),
                    50L,
                    "PTR-000001",
                    60L,
                    "PTT-000001",
                    "Standard",
                    70L,
                    "PTP-000001",
                    COMPLETED_BOOKING.memberId(),
                    COMPLETED_AT,
                    null,
                    COMPLETED_AT.minusDays(1)
            );

    private ReadPtPort readPort;
    private BookingDirectory bookingDirectory;
    private PtRatingDirectoryService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPtPort.class);
        bookingDirectory = mock(BookingDirectory.class);
        service = new PtRatingDirectoryService(readPort, bookingDirectory);
        when(bookingDirectory.findScheduleByCode(COMPLETED_BOOKING.code()))
                .thenReturn(Optional.of(COMPLETED_BOOKING));
        when(readPort.findPtBookingByBookingId(COMPLETED_BOOKING.id()))
                .thenReturn(Optional.of(PT_BOOKING));
    }

    @Test
    void confirmsOnlyTheExactCompletedMemberTrainerSession() {
        var result = service.findCompletedSession(
                COMPLETED_BOOKING.code(),
                COMPLETED_BOOKING.memberId(),
                PT_BOOKING.trainerCode()
        );

        assertTrue(result.isPresent());
        assertEquals(PT_BOOKING.trainerId(), result.orElseThrow().trainerId());
        assertEquals(COMPLETED_AT, result.orElseThrow().completedAt());
    }

    @Test
    void rejectsWrongMemberOrTrainer() {
        assertTrue(service.findCompletedSession(
                COMPLETED_BOOKING.code(),
                999L,
                PT_BOOKING.trainerCode()
        ).isEmpty());
        assertTrue(service.findCompletedSession(
                COMPLETED_BOOKING.code(),
                COMPLETED_BOOKING.memberId(),
                "PTR-OTHER"
        ).isEmpty());
    }

    @Test
    void rejectsBookingWithoutBothCompletionMarkers() {
        BookingScheduleRef inProgress = new BookingScheduleRef(
                COMPLETED_BOOKING.id(),
                COMPLETED_BOOKING.code(),
                "PT",
                COMPLETED_BOOKING.memberId(),
                COMPLETED_BOOKING.branchId(),
                COMPLETED_BOOKING.startTime(),
                COMPLETED_BOOKING.endTime(),
                "IN_PROGRESS"
        );
        when(bookingDirectory.findScheduleByCode(inProgress.code()))
                .thenReturn(Optional.of(inProgress));

        assertTrue(service.findCompletedSession(
                inProgress.code(),
                inProgress.memberId(),
                PT_BOOKING.trainerCode()
        ).isEmpty());
    }
}
