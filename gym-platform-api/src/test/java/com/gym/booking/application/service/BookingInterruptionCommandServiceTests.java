package com.gym.booking.application.service;

import com.gym.booking.api.GroupBookingInterruptionRequest;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.port.out.WriteBookingInterruptionPort;
import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingQuotaType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.branch.api.BranchDirectory;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingInterruptionCommandServiceTests {
    private static final OffsetDateTime NOW =
            OffsetDateTime.parse("2026-08-12T09:00:00Z");

    @Test
    void groupInterruptionOnlyCreatesRequestsForMembersWhoAlreadyCheckedIn() {
        ReadBookingPort read = mock(ReadBookingPort.class);
        WriteBookingInterruptionPort interruptions =
                mock(WriteBookingInterruptionPort.class);
        WriteBookingLifecyclePort lifecycle = mock(WriteBookingLifecyclePort.class);
        WriteBookingPort bookings = mock(WriteBookingPort.class);
        BookingInterruptionCommandService service = new BookingInterruptionCommandService(
                read,
                interruptions,
                lifecycle,
                bookings,
                mock(BranchDirectory.class),
                mock(BranchAuthorizationService.class),
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-12T09:00:00Z"), ZoneOffset.UTC)
        );
        Booking checkedIn = booking(101L, BookingStatus.CHECKED_IN);
        Booking inProgress = booking(102L, BookingStatus.IN_PROGRESS);
        Booking notArrived = booking(103L, BookingStatus.CONFIRMED);
        when(read.lockByIds(List.of(101L, 102L, 103L)))
                .thenReturn(List.of(checkedIn, inProgress, notArrived));
        when(interruptions.abortGroup(any(), eq("GCI-000001"), eq(9L), eq(NOW)))
                .thenReturn(List.of(
                        interrupted(checkedIn, "INT-000101"),
                        interrupted(inProgress, "INT-000102")
                ));

        var result = service.interrupt(new GroupBookingInterruptionRequest(
                List.of(103L, 101L, 102L),
                "GROUP_CLASS",
                "GCI-000001",
                "FACILITY_INCIDENT",
                9L
        ));

        assertEquals(2, result.interruptions().size());
        assertEquals(1, result.ignoredTerminalBookings());
        verify(interruptions, never()).abort(notArrived.code(), notArrived.status(), NOW);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WriteBookingInterruptionPort.NewGroupInterruption>> inserted =
                ArgumentCaptor.forClass(List.class);
        verify(interruptions).abortGroup(
                inserted.capture(), eq("GCI-000001"), eq(9L), eq(NOW)
        );
        assertEquals(
                List.of(BookingStatus.CHECKED_IN, BookingStatus.IN_PROGRESS),
                inserted.getValue().stream()
                        .map(WriteBookingInterruptionPort.NewGroupInterruption::expectedStatus)
                        .toList()
        );
    }

    private static Booking booking(long id, BookingStatus status) {
        return new Booking(
                id,
                "BKG-" + id,
                BookingType.GROUP_CLASS,
                id + 1000,
                1L,
                BookingPeriod.of(NOW.minusHours(1), NOW.plusHours(1)),
                status,
                BookingPaymentStatus.PAID,
                BookingQuotaType.CLASS_SESSION,
                BigDecimal.ONE,
                null,
                null,
                0L
        );
    }

    private static WriteBookingInterruptionPort.GroupInterruptedBooking interrupted(
            Booking booking,
            String interruptionCode
    ) {
        return new WriteBookingInterruptionPort.GroupInterruptedBooking(
                booking.id(),
                booking.code(),
                BookingStatus.ABORTED,
                interruptionCode,
                NOW
        );
    }
}
