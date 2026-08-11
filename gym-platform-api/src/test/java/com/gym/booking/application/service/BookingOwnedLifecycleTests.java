package com.gym.booking.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingCancellationRef;
import com.gym.booking.api.BookingOwnedActionRequest;
import com.gym.booking.api.BookingOwnedCancellationRequest;
import com.gym.booking.application.port.out.ReadBookingPort;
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
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingOwnedLifecycleTests {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-06T03:00:00Z"),
            ZoneOffset.UTC
    );
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final Booking BOOKING = new Booking(
            1L,
            "BKG-000001",
            BookingType.GROUP_CLASS,
            2L,
            3L,
            BookingPeriod.of(NOW.plusHours(11), NOW.plusHours(12)),
            BookingStatus.CONFIRMED,
            BookingPaymentStatus.UNPAID,
            BookingQuotaType.CLASS_SESSION,
            BigDecimal.ONE,
            null,
            null,
            0L
    );

    private ReadBookingPort readPort;
    private WriteBookingLifecyclePort lifecyclePort;
    private BranchAuthorizationService authorizationService;
    private BookingLifecycleCommandService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadBookingPort.class);
        lifecyclePort = mock(WriteBookingLifecyclePort.class);
        WriteBookingPort writePort = mock(WriteBookingPort.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        authorizationService = mock(BranchAuthorizationService.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        StaffDirectory staffDirectory = mock(StaffDirectory.class);
        when(staffDirectory.findRefById(9L)).thenReturn(Optional.of(
                new StaffRef(9L, "STF-009", "Staff Actor")
        ));
        service = new BookingLifecycleCommandService(
                readPort,
                lifecyclePort,
                writePort,
                branchDirectory,
                authorizationService,
                outboxRecorder,
                staffDirectory,
                mock(AuditRecorder.class),
                CLOCK
        );
        when(readPort.findByCode(BOOKING.code())).thenReturn(Optional.of(BOOKING));
    }

    @Test
    void owningVerticalCancellationUsesTheBookingPolicyWithoutControllerAuthorization() {
        when(lifecyclePort.cancel(any(), any(), any(), any())).thenReturn(Optional.of(
                new WriteBookingLifecyclePort.TransitionedBooking(
                        BOOKING.id(),
                        BOOKING.code(),
                        BookingStatus.CANCELLED
                )
        ));

        BookingCancellationRef result = service.cancel(
                new BookingOwnedCancellationRequest(
                        BOOKING.code(),
                        "GROUP_CLASS",
                        "MEMBER",
                        "Changed schedule",
                        9L
                )
        );

        assertEquals("CANCELLED", result.status());
        assertTrue(result.quotaRestorationEligible());
        verify(authorizationService, never()).requireBranchPermission(any(), any(), any());
    }

    @Test
    void owningVerticalMustMatchTheActualBookingType() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.checkIn(new BookingOwnedActionRequest(
                        BOOKING.code(),
                        "PT",
                        9L
                ))
        );

        assertEquals(
                "Booking BKG-000001 is not owned by PT",
                exception.getMessage()
        );
        verify(lifecyclePort, never()).markCheckedIn(any(), any());
    }
}
