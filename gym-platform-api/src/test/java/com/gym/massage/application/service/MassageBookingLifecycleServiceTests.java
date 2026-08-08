package com.gym.massage.application.service;

import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.massage.application.command.MassageBookingActionCommand;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingDetail;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.BranchPermissionGrant;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MassageBookingLifecycleServiceTests {
    private static final RoleRef MASSAGE_ROLE = new RoleRef(
            5L,
            "MASSAGE_STAFF",
            "Massage Staff",
            "BRANCH"
    );
    private static final BranchRef BRANCH = new BranchRef(
            2L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final BookingScheduleRef BOOKING = new BookingScheduleRef(
            10L,
            "BKG-000010",
            "MASSAGE",
            3L,
            BRANCH.id(),
            OffsetDateTime.parse("2026-08-10T09:00:00+07:00"),
            OffsetDateTime.parse("2026-08-10T10:00:00+07:00"),
            "CONFIRMED"
    );
    private static final ReadMassagePort.MassageBookingSource OWNED_BOOKING =
            new ReadMassagePort.MassageBookingSource(
                    20L,
                    BOOKING.id(),
                    30L,
                    40L,
                    50L,
                    true,
                    BigDecimal.ZERO,
                    60L,
                    null,
                    null,
                    "VND",
                    BOOKING.startTime().minusDays(1)
            );
    private static final ReadMassagePort.MassageRoomSource ROOM =
            new ReadMassagePort.MassageRoomSource(
                    OWNED_BOOKING.roomId(),
                    "MSR-000001",
                    BRANCH.id(),
                    70L,
                    "Massage Room",
                    MassageRoomStatus.AVAILABLE,
                    BOOKING.startTime().minusDays(1),
                    BOOKING.startTime().minusDays(1)
            );
    private static final MassageOwnedBookingSupport.OwnedMassageBooking OWNED =
            new MassageOwnedBookingSupport.OwnedMassageBooking(
                    BOOKING,
                    OWNED_BOOKING,
                    ROOM,
                    BRANCH
            );

    private MassageOwnedBookingSupport support;
    private WriteMassagePort writePort;
    private BookingOwnedLifecycle bookingLifecycle;
    private BranchAuthorizationService authorizationService;
    private MassageBookingLifecycleService service;

    @BeforeEach
    void setUp() {
        support = mock(MassageOwnedBookingSupport.class);
        writePort = mock(WriteMassagePort.class);
        bookingLifecycle = mock(BookingOwnedLifecycle.class);
        RoleDirectory roleDirectory = mock(RoleDirectory.class);
        authorizationService = mock(BranchAuthorizationService.class);
        MassageBookingAssembler assembler = mock(MassageBookingAssembler.class);
        service = new MassageBookingLifecycleService(
                support,
                writePort,
                bookingLifecycle,
                roleDirectory,
                authorizationService,
                assembler,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );

        when(support.requireOwned(BOOKING.code())).thenReturn(OWNED);
        when(roleDirectory.findRefByCode(MASSAGE_ROLE.code()))
                .thenReturn(Optional.of(MASSAGE_ROLE));
        when(assembler.toDetail(any(), any())).thenReturn(mock(MassageBookingDetail.class));
    }

    @Test
    void massageStaffOnlyGrantCannotManageAnotherStaffBooking() {
        StaffPrincipalRef anotherStaff = new StaffPrincipalRef(
                90L,
                91L,
                "STF-OTHER",
                "Other Massage Staff"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(
                        anotherStaff,
                        Set.of(MASSAGE_ROLE.id())
                ));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.start(command())
        );

        assertEquals(
                "Massage staff may manage attendance only for their own bookings",
                exception.getMessage()
        );
        verify(bookingLifecycle, never()).start(any());
    }

    @Test
    void branchManagerCanManageAnyMassageBooking() {
        StaffPrincipalRef manager = new StaffPrincipalRef(
                90L,
                91L,
                "STF-MANAGER",
                "Branch Manager"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(manager, Set.of(999L)));
        when(bookingLifecycle.start(any())).thenReturn(new BookingRef(
                BOOKING.id(),
                BOOKING.code(),
                "IN_PROGRESS"
        ));

        service.start(command());

        verify(bookingLifecycle).start(any());
    }

    @Test
    void noShowDoesNotRestoreFreeQuota() {
        StaffPrincipalRef manager = new StaffPrincipalRef(
                90L,
                91L,
                "STF-MANAGER",
                "Branch Manager"
        );
        when(authorizationService.requireBranchPermissionGrant(any(), any(), any()))
                .thenReturn(new BranchPermissionGrant(manager, Set.of(999L)));
        when(bookingLifecycle.markNoShow(any())).thenReturn(new BookingRef(
                BOOKING.id(),
                BOOKING.code(),
                "NO_SHOW"
        ));

        service.markNoShow(command());

        verify(bookingLifecycle).markNoShow(any());
        verify(writePort, never()).restoreFreeQuota(anyLong(), any());
    }

    private static MassageBookingActionCommand command() {
        return MassageBookingActionCommand.from(BOOKING.code(), "subject");
    }
}
