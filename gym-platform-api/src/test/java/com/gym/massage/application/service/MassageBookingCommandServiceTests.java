package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.booking.api.ConfirmedBookingRequest;
import com.gym.booking.api.PendingBookingRef;
import com.gym.booking.api.PendingPaymentBookingRequest;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.massage.application.command.CreateMassageBookingCommand;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingDetail;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.membership.api.MassageEntitlementDirectory;
import com.gym.membership.api.MassageEntitlementRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MassageBookingCommandServiceTests {
    private static final OffsetDateTime START = OffsetDateTime.parse(
            "2026-08-10T09:00:00+07:00"
    );
    private static final LocalDate WEEK = LocalDate.of(2026, 8, 10);
    private static final BranchRef BRANCH = new BranchRef(
            2L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final MemberRef MEMBER = new MemberRef(
            3L,
            "MEM-003",
            "Member",
            "0900000000",
            BRANCH.id(),
            MemberStatus.ACTIVE
    );
    private static final StaffRef MASSAGE_STAFF = new StaffRef(
            4L,
            "STF-004",
            "Massage Staff"
    );
    private static final RoleRef MASSAGE_ROLE = new RoleRef(
            5L,
            "MASSAGE_STAFF",
            "Massage Staff",
            "BRANCH"
    );
    private static final ReadMassagePort.MassageServiceSource SERVICE =
            new ReadMassagePort.MassageServiceSource(
                    6L,
                    "MSV-000001",
                    "Deep Tissue",
                    60,
                    new BigDecimal("300000"),
                    "VND",
                    true,
                    START.minusDays(1),
                    START.minusDays(1)
            );
    private static final ReadMassagePort.MassageRoomSource ROOM =
            new ReadMassagePort.MassageRoomSource(
                    7L,
                    "MSR-000001",
                    BRANCH.id(),
                    8L,
                    "Massage Room",
                    MassageRoomStatus.AVAILABLE,
                    START.minusDays(1),
                    START.minusDays(1)
            );

    private ReadMassagePort readPort;
    private WriteMassagePort writePort;
    private MassageEntitlementDirectory entitlementDirectory;
    private BookingProvisioning bookingProvisioning;
    private BookingDirectory bookingDirectory;
    private MassageBookingAssembler assembler;
    private MassageBookingCommandService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadMassagePort.class);
        writePort = mock(WriteMassagePort.class);
        MemberDirectory memberDirectory = mock(MemberDirectory.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        StaffDirectory staffDirectory = mock(StaffDirectory.class);
        RoleDirectory roleDirectory = mock(RoleDirectory.class);
        entitlementDirectory = mock(MassageEntitlementDirectory.class);
        bookingProvisioning = mock(BookingProvisioning.class);
        bookingDirectory = mock(BookingDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        assembler = mock(MassageBookingAssembler.class);
        service = new MassageBookingCommandService(
                readPort,
                writePort,
                memberDirectory,
                branchDirectory,
                staffDirectory,
                roleDirectory,
                entitlementDirectory,
                bookingProvisioning,
                bookingDirectory,
                authorizationService,
                assembler,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );

        when(readPort.findServiceByCode(SERVICE.code())).thenReturn(Optional.of(SERVICE));
        when(readPort.findRoomByCode(ROOM.code())).thenReturn(Optional.of(ROOM));
        when(branchDirectory.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(memberDirectory.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(roleDirectory.findRefByCode(MASSAGE_ROLE.code()))
                .thenReturn(Optional.of(MASSAGE_ROLE));
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                MASSAGE_STAFF.employeeCode(),
                BRANCH.id(),
                MASSAGE_ROLE.id()
        )).thenReturn(Optional.of(MASSAGE_STAFF));
        when(readPort.listStaffAvailability(MASSAGE_STAFF.id(), BRANCH.id()))
                .thenReturn(java.util.List.of(new ReadMassagePort.StaffAvailabilitySource(
                        9L,
                        MASSAGE_STAFF.id(),
                        BRANCH.id(),
                        1,
                        LocalTime.of(8, 0),
                        LocalTime.of(18, 0)
                )));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(10L, 11L, "STF-ADMIN", "Admin"));
        when(writePort.lockRoom(ROOM.id())).thenReturn(Optional.of(MassageRoomStatus.AVAILABLE));
    }

    @Test
    void consumesOneFreeSessionAndCreatesBothResourceSlots() {
        when(entitlementDirectory.findMassageEntitlement(MEMBER.id(), START))
                .thenReturn(new MassageEntitlementRef(true, 3));
        when(readPort.findWeeklyUsage(MEMBER.id(), WEEK)).thenReturn(Optional.empty());
        when(writePort.upsertWeeklyUsage(MEMBER.id(), WEEK, 3))
                .thenReturn(balance(0));
        when(writePort.consumeFreeQuota(12L)).thenReturn(1);
        when(bookingProvisioning.createConfirmedWithEntitlement(any()))
                .thenReturn(new BookingRef(13L, "BKG-000013", "CONFIRMED"));
        stubCreatedBooking(13L, "BKG-000013", true, BigDecimal.ZERO, 12L);

        service.handle(command());

        ArgumentCaptor<ConfirmedBookingRequest> request = ArgumentCaptor.forClass(
                ConfirmedBookingRequest.class
        );
        verify(bookingProvisioning).createConfirmedWithEntitlement(request.capture());
        assertEquals(2, request.getValue().resources().size());
        assertEquals("MASSAGE_ROOM", request.getValue().resources().get(0).resourceType());
        assertEquals("MASSAGE_STAFF", request.getValue().resources().get(1).resourceType());
        verify(writePort).consumeFreeQuota(12L);
    }

    @Test
    void consumesRecoveryCreditBeforeAvailableWeeklyQuota() {
        OffsetDateTime vipValidTo = START.plusDays(45);
        when(entitlementDirectory.findMassageEntitlement(MEMBER.id(), START))
                .thenReturn(new MassageEntitlementRef(true, 3, 77L, vipValidTo));
        when(readPort.existsAvailableRecoveryCredit(MEMBER.id(), START)).thenReturn(true);
        when(writePort.upsertWeeklyUsage(MEMBER.id(), WEEK, 3)).thenReturn(balance(0));
        when(bookingProvisioning.createConfirmedWithEntitlement(any()))
                .thenReturn(new BookingRef(13L, "BKG-000013", "CONFIRMED"));
        when(writePort.consumeRecoveryCredit(
                MEMBER.id(),
                13L,
                START,
                OffsetDateTime.parse("2026-08-08T03:00:00Z")
        ))
                .thenReturn(Optional.of(new WriteMassagePort.ConsumedRecoveryCredit(
                        88L,
                        "MRC-000088",
                        77L,
                        vipValidTo
                )));
        stubCreatedBooking(13L, "BKG-000013", true, BigDecimal.ZERO, null);

        service.handle(command());

        ArgumentCaptor<WriteMassagePort.NewMassageBooking> booking =
                ArgumentCaptor.forClass(WriteMassagePort.NewMassageBooking.class);
        verify(writePort).insertBooking(booking.capture());
        assertEquals(88L, booking.getValue().recoveryCreditId());
        assertEquals(null, booking.getValue().weeklyUsageId());
        verify(writePort, never()).consumeFreeQuota(anyLong());
    }

    @Test
    void createsPendingPaymentWithoutConsumingQuotaWhenWeekIsExhausted() {
        when(entitlementDirectory.findMassageEntitlement(MEMBER.id(), START))
                .thenReturn(new MassageEntitlementRef(true, 3));
        when(readPort.findWeeklyUsage(MEMBER.id(), WEEK))
                .thenReturn(Optional.of(usage(3)));
        when(writePort.upsertWeeklyUsage(MEMBER.id(), WEEK, 3))
                .thenReturn(balance(3));
        when(bookingProvisioning.createPendingPayment(any()))
                .thenReturn(new PendingBookingRef(
                        14L,
                        "BKG-000014",
                        "PENDING_PAYMENT",
                        START.minusMinutes(15)
                ));
        stubCreatedBooking(14L, "BKG-000014", false, SERVICE.price(), null);

        service.handle(command());

        ArgumentCaptor<PendingPaymentBookingRequest> request = ArgumentCaptor.forClass(
                PendingPaymentBookingRequest.class
        );
        verify(bookingProvisioning).createPendingPayment(request.capture());
        assertEquals(2, request.getValue().resources().size());
        verify(writePort, never()).consumeFreeQuota(anyLong());
    }

    @Test
    void createsFullPricePendingPaymentForNonVipMember() {
        when(entitlementDirectory.findMassageEntitlement(MEMBER.id(), START))
                .thenReturn(new MassageEntitlementRef(false, 0));
        when(bookingProvisioning.createPendingPayment(any()))
                .thenReturn(new PendingBookingRef(
                        14L,
                        "BKG-000014",
                        "PENDING_PAYMENT",
                        START.minusMinutes(15)
                ));
        stubCreatedBooking(14L, "BKG-000014", false, SERVICE.price(), null);

        service.handle(command());

        verify(bookingProvisioning).createPendingPayment(any());
        verify(writePort, never()).upsertWeeklyUsage(anyLong(), any(), anyInt());
        verify(writePort, never()).consumeFreeQuota(anyLong());
    }

    @Test
    void losingTheLastFreeSessionReturnsPriceAndNeverFallsBackToPayment() {
        when(entitlementDirectory.findMassageEntitlement(MEMBER.id(), START))
                .thenReturn(new MassageEntitlementRef(true, 3));
        when(readPort.findWeeklyUsage(MEMBER.id(), WEEK))
                .thenReturn(Optional.of(usage(2)));
        when(writePort.upsertWeeklyUsage(MEMBER.id(), WEEK, 3))
                .thenReturn(balance(2));
        when(writePort.consumeFreeQuota(12L)).thenReturn(0);
        when(writePort.lockWeeklyUsage(12L)).thenReturn(Optional.of(balance(3)));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command())
        );

        assertEquals(
                "Massage free quota changed concurrently; 0 free sessions remain for week "
                        + "2026-08-10. Retry will cost 300000 VND for service Deep Tissue "
                        + "(MSV-000001)",
                exception.getMessage()
        );
        verify(bookingProvisioning, never()).createPendingPayment(any());
        verify(bookingProvisioning, never()).createConfirmedWithEntitlement(any());
    }

    private void stubCreatedBooking(
            long bookingId,
            String bookingCode,
            boolean free,
            BigDecimal amount,
            Long usageId
    ) {
        BookingScheduleRef booking = new BookingScheduleRef(
                bookingId,
                bookingCode,
                "MASSAGE",
                MEMBER.id(),
                BRANCH.id(),
                START,
                START.plusMinutes(SERVICE.durationMinutes()),
                free ? "CONFIRMED" : "PENDING_PAYMENT"
        );
        ReadMassagePort.MassageBookingSource owned = new ReadMassagePort.MassageBookingSource(
                15L,
                bookingId,
                SERVICE.id(),
                ROOM.id(),
                MASSAGE_STAFF.id(),
                free,
                amount,
                usageId,
                null,
                null,
                SERVICE.currency(),
                START.minusDays(1)
        );
        when(writePort.insertBooking(any()))
                .thenReturn(new WriteMassagePort.InsertedMassageBooking(owned.id()));
        when(bookingDirectory.findScheduleByCode(bookingCode)).thenReturn(Optional.of(booking));
        when(readPort.findBookingByBookingId(bookingId)).thenReturn(Optional.of(owned));
        when(assembler.toDetail(booking, owned)).thenReturn(mock(MassageBookingDetail.class));
    }

    private static WriteMassagePort.WeeklyUsageBalance balance(int used) {
        return new WriteMassagePort.WeeklyUsageBalance(
                12L,
                MEMBER.id(),
                WEEK,
                3,
                used
        );
    }

    private static ReadMassagePort.WeeklyUsageSource usage(int used) {
        return new ReadMassagePort.WeeklyUsageSource(
                12L,
                MEMBER.id(),
                WEEK,
                3,
                used
        );
    }

    private static CreateMassageBookingCommand command() {
        return CreateMassageBookingCommand.from(
                MEMBER.code(),
                BRANCH.code(),
                SERVICE.code(),
                ROOM.code(),
                MASSAGE_STAFF.employeeCode(),
                START.toString(),
                "00000000-0000-0000-0000-000000000001"
        );
    }
}
