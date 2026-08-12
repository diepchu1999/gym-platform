package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingInterruptionRef;
import com.gym.booking.api.BookingOwnedInterruption;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.InterruptPrivateRoomBookingCommand;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.security.api.SecurityPermission;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrivateRoomBookingInterruptionServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-12T02:00:00Z");

    private PrivateRoomOwnedBookingSupport support;
    private WritePrivateRoomPort writePort;
    private BookingOwnedInterruption bookingInterruption;
    private PrivateRoomBookingInterruptionService service;

    @BeforeEach
    void setUp() {
        support = mock(PrivateRoomOwnedBookingSupport.class);
        writePort = mock(WritePrivateRoomPort.class);
        bookingInterruption = mock(BookingOwnedInterruption.class);
        service = new PrivateRoomBookingInterruptionService(
                support,
                writePort,
                bookingInterruption,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-12T02:00:00Z"), ZoneOffset.UTC)
        );
        when(support.authorize(any(), any(), any(SecurityPermission.class)))
                .thenReturn(new StaffPrincipalRef(8L, 9L, "STF-000008", "Manager"));
    }

    @Test
    void br058IncidentDoesNotRestoreQuotaBeforeManagerApproval() {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = owned();
        when(support.requireOwned(owned.booking().code())).thenReturn(owned);
        when(writePort.lockRoom(owned.room().id()))
                .thenReturn(Optional.of(PrivateRoomStatus.IN_USE));
        when(writePort.updateStatus(
                owned.room().id(), PrivateRoomStatus.IN_USE, PrivateRoomStatus.CLEANING
        )).thenReturn(1);
        when(bookingInterruption.interrupt(any())).thenReturn(new BookingInterruptionRef(
                "INT-000001",
                owned.booking().id(),
                owned.booking().code(),
                "ABORTED",
                "REFUND_PENDING",
                "PENDING_APPROVAL",
                true,
                true,
                true
        ));

        var result = service.handle(InterruptPrivateRoomBookingCommand.from(
                owned.booking().code(), "FACILITY_INCIDENT", "manager-sub"
        ));

        assertFalse(result.quotaRestored());
        verify(writePort, never()).restoreUsedQuota(any(Long.class), any());
    }

    private static PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned() {
        BookingScheduleRef booking = new BookingScheduleRef(
                20L,
                "BKG-000020",
                "PRIVATE_ROOM",
                21L,
                22L,
                NOW.minusMinutes(30),
                NOW.plusMinutes(30),
                "IN_PROGRESS"
        );
        ReadPrivateRoomPort.PrivateRoomBookingSource ownedBooking =
                new ReadPrivateRoomPort.PrivateRoomBookingSource(
                        30L,
                        booking.id(),
                        31L,
                        booking.memberId(),
                        32L,
                        60,
                        60,
                        0,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        "VND",
                        null,
                        null,
                        null,
                        NOW.minusDays(1)
                );
        ReadPrivateRoomPort.PrivateRoomSource room = new ReadPrivateRoomPort.PrivateRoomSource(
                31L,
                "PRR-000031",
                booking.branchId(),
                33L,
                "VIP Room",
                4,
                new BigDecimal("300000"),
                "VND",
                PrivateRoomStatus.IN_USE,
                NOW.minusDays(1),
                NOW.minusDays(1)
        );
        return new PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking(
                booking,
                ownedBooking,
                room,
                new BranchRef(booking.branchId(), "HCM-Q1", "District 1", true)
        );
    }
}
