package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.booking.api.PendingBookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.membership.api.PrivateRoomEntitlementDirectory;
import com.gym.membership.api.PrivateRoomEntitlementRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.CreatePrivateRoomBookingCommand;
import com.gym.privateroom.application.port.in.PrivateRoomQuotaAutomationUseCase;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrivateRoomBookingCommandServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");
    private static final OffsetDateTime START = OffsetDateTime.parse(
            "2026-08-10T10:00:00+07:00"
    );
    private static final OffsetDateTime END = START.plusMinutes(120);
    private static final BranchRef BRANCH = new BranchRef(
            1L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final MemberRef MEMBER = new MemberRef(
            2L,
            "MEM-000001",
            "Member",
            "0900000000",
            BRANCH.id(),
            MemberStatus.ACTIVE
    );
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            3L,
            4L,
            "STF-000001",
            "Manager"
    );
    private static final ReadPrivateRoomPort.PrivateRoomSource ROOM =
            new ReadPrivateRoomPort.PrivateRoomSource(
                    5L,
                    "PRR-000001",
                    BRANCH.id(),
                    6L,
                    "VIP Room",
                    4,
                    new BigDecimal("300000"),
                    "VND",
                    PrivateRoomStatus.AVAILABLE,
                    NOW,
                    NOW
            );
    private static final WritePrivateRoomPort.QuotaBalance QUOTA =
            new WritePrivateRoomPort.QuotaBalance(
                    7L,
                    MEMBER.id(),
                    LocalDate.of(2026, 8, 1),
                    120,
                    0,
                    0
            );

    private ReadPrivateRoomPort readPort;
    private WritePrivateRoomPort writePort;
    private PrivateRoomEntitlementDirectory entitlementDirectory;
    private BookingProvisioning bookingProvisioning;
    private PrivateRoomQuotaAutomationUseCase quotaAutomation;
    private PrivateRoomBookingCommandService service;
    private PrivateRoomBookingDetail expectedDetail;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPrivateRoomPort.class);
        writePort = mock(WritePrivateRoomPort.class);
        MemberDirectory memberDirectory = mock(MemberDirectory.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        entitlementDirectory = mock(PrivateRoomEntitlementDirectory.class);
        bookingProvisioning = mock(BookingProvisioning.class);
        BookingDirectory bookingDirectory = mock(BookingDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        quotaAutomation = mock(PrivateRoomQuotaAutomationUseCase.class);
        PrivateRoomBookingAssembler assembler = mock(PrivateRoomBookingAssembler.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new PrivateRoomBookingCommandService(
                readPort,
                writePort,
                memberDirectory,
                branchDirectory,
                entitlementDirectory,
                bookingProvisioning,
                bookingDirectory,
                authorizationService,
                quotaAutomation,
                assembler,
                outboxRecorder,
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );

        when(readPort.findByCode(ROOM.code())).thenReturn(Optional.of(ROOM));
        when(branchDirectory.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(ACTOR);
        when(writePort.lockRoom(ROOM.id())).thenReturn(Optional.of(PrivateRoomStatus.AVAILABLE));
        when(memberDirectory.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(writePort.upsertQuota(anyLong(), any(), anyInt())).thenReturn(QUOTA);
        when(writePort.lockQuota(QUOTA.id())).thenReturn(Optional.of(QUOTA));
        when(writePort.insertBooking(any()))
                .thenReturn(new WritePrivateRoomPort.InsertedPrivateRoomBooking(30L));

        BookingScheduleRef booking = new BookingScheduleRef(
                20L,
                "BKG-000001",
                "PRIVATE_ROOM",
                MEMBER.id(),
                BRANCH.id(),
                START,
                END,
                "CONFIRMED"
        );
        ReadPrivateRoomPort.PrivateRoomBookingSource owned = ownedBooking(booking.id());
        when(bookingDirectory.findScheduleByCode(booking.code()))
                .thenReturn(Optional.of(booking));
        when(readPort.findBookingByBookingId(booking.id())).thenReturn(Optional.of(owned));
        expectedDetail = mock(PrivateRoomBookingDetail.class);
        when(assembler.toDetail(booking, owned)).thenReturn(expectedDetail);
    }

    @Test
    void quotaOnlyBookingConsumesQuotaBeforeCreatingConfirmedBooking() {
        when(entitlementDirectory.findPrivateRoomEntitlement(MEMBER.id(), START))
                .thenReturn(new PrivateRoomEntitlementRef(true, 120));
        when(writePort.consumeQuota(QUOTA.id(), 120)).thenReturn(1);
        when(bookingProvisioning.createConfirmedWithEntitlement(any()))
                .thenReturn(new BookingRef(20L, "BKG-000001", "CONFIRMED"));

        PrivateRoomBookingDetail result = service.handle(command());

        assertSame(expectedDetail, result);
        InOrder order = inOrder(writePort, bookingProvisioning);
        order.verify(writePort).consumeQuota(QUOTA.id(), 120);
        order.verify(bookingProvisioning).createConfirmedWithEntitlement(any());
        order.verify(writePort).insertBooking(any());
        verify(writePort, never()).reserveQuota(anyLong(), anyInt());
    }

    @Test
    void mixedBookingReservesRemainingQuotaAndSnapshotsPaidQuote() {
        OffsetDateTime holdExpiresAt = NOW.plusMinutes(15);
        WritePrivateRoomPort.QuotaBalance halfUsed = new WritePrivateRoomPort.QuotaBalance(
                QUOTA.id(),
                MEMBER.id(),
                QUOTA.yearMonth(),
                120,
                60,
                0
        );
        when(entitlementDirectory.findPrivateRoomEntitlement(MEMBER.id(), START))
                .thenReturn(new PrivateRoomEntitlementRef(true, 120));
        when(writePort.lockQuota(QUOTA.id())).thenReturn(Optional.of(halfUsed));
        when(bookingProvisioning.createPendingPayment(any()))
                .thenReturn(new PendingBookingRef(
                        20L,
                        "BKG-000001",
                        "PENDING_PAYMENT",
                        holdExpiresAt
                ));
        when(writePort.reserveQuota(QUOTA.id(), 60)).thenReturn(1);

        service.handle(command());

        InOrder order = inOrder(bookingProvisioning, writePort);
        order.verify(bookingProvisioning).createPendingPayment(any());
        order.verify(writePort).reserveQuota(QUOTA.id(), 60);
        order.verify(writePort).insertReservation(
                new WritePrivateRoomPort.NewQuotaReservation(
                        20L,
                        QUOTA.id(),
                        60,
                        holdExpiresAt
                )
        );
        ArgumentCaptor<WritePrivateRoomPort.NewPrivateRoomBooking> bookingCaptor =
                ArgumentCaptor.forClass(WritePrivateRoomPort.NewPrivateRoomBooking.class);
        verify(writePort).insertBooking(bookingCaptor.capture());
        assertEquals(60, bookingCaptor.getValue().quotaMinutes());
        assertEquals(60, bookingCaptor.getValue().paidMinutes());
        assertEquals(new BigDecimal("300000"), bookingCaptor.getValue().paidAmount());
        assertEquals(holdExpiresAt, bookingCaptor.getValue().paymentHoldExpiresAt());
    }

    @Test
    void quotaReservationRaceLoserRollsBackWithoutOwnershipRow() {
        when(entitlementDirectory.findPrivateRoomEntitlement(MEMBER.id(), START))
                .thenReturn(new PrivateRoomEntitlementRef(true, 60));
        when(bookingProvisioning.createPendingPayment(any()))
                .thenReturn(new PendingBookingRef(
                        20L,
                        "BKG-000001",
                        "PENDING_PAYMENT",
                        NOW.plusMinutes(15)
                ));
        when(writePort.reserveQuota(QUOTA.id(), 60)).thenReturn(0);

        assertThrows(DomainException.class, () -> service.handle(command()));

        verify(writePort, never()).insertReservation(any());
        verify(writePort, never()).insertBooking(any());
    }

    private static CreatePrivateRoomBookingCommand command() {
        return CreatePrivateRoomBookingCommand.from(
                MEMBER.code(),
                BRANCH.code(),
                ROOM.code(),
                START.toString(),
                END.toString(),
                "subject"
        );
    }

    private static ReadPrivateRoomPort.PrivateRoomBookingSource ownedBooking(
            long bookingId
    ) {
        return new ReadPrivateRoomPort.PrivateRoomBookingSource(
                30L,
                bookingId,
                ROOM.id(),
                MEMBER.id(),
                QUOTA.id(),
                120,
                120,
                0,
                BigDecimal.ZERO,
                ROOM.hourlyPrice(),
                ROOM.currency(),
                null,
                null,
                null,
                NOW
        );
    }
}
