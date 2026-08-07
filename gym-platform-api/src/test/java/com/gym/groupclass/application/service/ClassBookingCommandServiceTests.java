package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.BookClassSessionCommand;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassBookingDetail;
import com.gym.groupclass.domain.ClassAttendanceStatus;
import com.gym.groupclass.domain.ClassPass;
import com.gym.groupclass.domain.ClassPassStatus;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.kyc.api.KycDirectory;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassBookingCommandServiceTests {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-06T03:00:00Z"),
            ZoneOffset.UTC
    );
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);
    private static final BranchRef BRANCH = new BranchRef(2L, "HCM-Q1", "District 1", true);
    private static final MemberRef MEMBER = new MemberRef(
            3L,
            "MEM-001",
            "Member",
            "0900000000",
            BRANCH.id(),
            MemberStatus.ACTIVE
    );
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            4L,
            5L,
            "STF-ADMIN",
            "Admin"
    );
    private static final ReadGroupClassPort.ClassSessionSource SESSION = session();
    private static final ClassPass PASS = new ClassPass(
            7L,
            "GCP-000001",
            MEMBER.id(),
            SESSION.classTypeId(),
            10,
            3,
            NOW.minusDays(1),
            NOW.plusDays(30),
            ClassPassStatus.ACTIVE
    );
    private static final BookingRef BOOKING = new BookingRef(
            8L,
            "BKG-000001",
            "CONFIRMED"
    );

    private ReadGroupClassPort readPort;
    private WriteGroupClassPort writePort;
    private KycDirectory kycDirectory;
    private BookingProvisioning bookingProvisioning;
    private ClassBookingDetailAssembler assembler;
    private ClassBookingCommandService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadGroupClassPort.class);
        writePort = mock(WriteGroupClassPort.class);
        MemberDirectory memberDirectory = mock(MemberDirectory.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        kycDirectory = mock(KycDirectory.class);
        bookingProvisioning = mock(BookingProvisioning.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        assembler = mock(ClassBookingDetailAssembler.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new ClassBookingCommandService(
                readPort,
                writePort,
                memberDirectory,
                branchDirectory,
                kycDirectory,
                bookingProvisioning,
                authorizationService,
                assembler,
                outboxRecorder,
                CLOCK
        );

        when(readPort.findSessionByCode(SESSION.code())).thenReturn(Optional.of(SESSION));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(ACTOR);
        when(memberDirectory.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(readPort.findPassByCode(PASS.code())).thenReturn(Optional.of(PASS));
        when(writePort.consumeClassPass(
                PASS.id(),
                MEMBER.id(),
                SESSION.classTypeId(),
                NOW
        )).thenReturn(1);
        when(writePort.incrementSessionBookingCount(SESSION.id())).thenReturn(1);
        when(bookingProvisioning.createConfirmedWithEntitlement(any()))
                .thenReturn(BOOKING);
        when(writePort.insertClassBooking(any())).thenReturn(
                new WriteGroupClassPort.InsertedClassBooking(9L, NOW)
        );
        when(readPort.findClassBookingByBookingId(BOOKING.id())).thenReturn(Optional.of(
                classBooking(PASS.id(), PASS.code())
        ));
        when(assembler.toDetail(any())).thenReturn(detail("CLASS_PASS", PASS.code()));
    }

    @Test
    void consumesPassBeforeCapacityAndBookingCreation() {
        ClassBookingDetail result = service.handle(passCommand());

        assertEquals(BOOKING.code(), result.bookingCode());
        InOrder order = inOrder(writePort, bookingProvisioning);
        order.verify(writePort).consumeClassPass(
                PASS.id(),
                MEMBER.id(),
                SESSION.classTypeId(),
                NOW
        );
        order.verify(writePort).incrementSessionBookingCount(SESSION.id());
        order.verify(bookingProvisioning).createConfirmedWithEntitlement(any());
        order.verify(writePort).insertClassBooking(any());
    }

    @Test
    void locksAndClaimsTrialBeforeCapacityAndBookingCreation() {
        when(kycDirectory.isTrialActive(MEMBER.id(), NOW)).thenReturn(true);
        when(readPort.existsUnrestoredTrialEntitlement(MEMBER.id())).thenReturn(false);
        when(readPort.findClassBookingByBookingId(BOOKING.id())).thenReturn(Optional.of(
                classBooking(null, null)
        ));
        when(assembler.toDetail(any())).thenReturn(detail("TRIAL", null));

        ClassBookingDetail result = service.handle(trialCommand());

        assertEquals("TRIAL", result.entitlementType());
        InOrder order = inOrder(kycDirectory, writePort, readPort, bookingProvisioning);
        order.verify(kycDirectory).isTrialActive(MEMBER.id(), NOW);
        order.verify(writePort).lockTrialEntitlement(MEMBER.id());
        order.verify(readPort).existsUnrestoredTrialEntitlement(MEMBER.id());
        order.verify(writePort).incrementSessionBookingCount(SESSION.id());
        order.verify(bookingProvisioning).createConfirmedWithEntitlement(any());
        order.verify(writePort).insertClassBooking(any());
    }

    @Test
    void rejectsTrialAlreadyClaimedUnderTheDatabaseLock() {
        when(kycDirectory.isTrialActive(MEMBER.id(), NOW)).thenReturn(true);
        when(readPort.existsUnrestoredTrialEntitlement(MEMBER.id())).thenReturn(true);

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(trialCommand())
        );

        assertEquals(
                "Trial group-class entitlement has already been consumed",
                exception.getMessage()
        );
        verify(writePort, never()).incrementSessionBookingCount(SESSION.id());
        verify(bookingProvisioning, never()).createConfirmedWithEntitlement(any());
    }

    @Test
    void rollsBackBeforeBookingCreationWhenTheLastSlotWasTaken() {
        when(writePort.incrementSessionBookingCount(SESSION.id())).thenReturn(0);

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(passCommand())
        );

        assertEquals(
                "Class session is full or no longer open for booking",
                exception.getMessage()
        );
        verify(writePort).consumeClassPass(
                PASS.id(),
                MEMBER.id(),
                SESSION.classTypeId(),
                NOW
        );
        verify(bookingProvisioning, never()).createConfirmedWithEntitlement(any());
    }

    private static BookClassSessionCommand passCommand() {
        return BookClassSessionCommand.from(
                SESSION.code(),
                MEMBER.code(),
                PASS.code(),
                "subject"
        );
    }

    private static BookClassSessionCommand trialCommand() {
        return BookClassSessionCommand.from(
                SESSION.code(),
                MEMBER.code(),
                null,
                "subject"
        );
    }

    private static ReadGroupClassPort.ClassSessionSource session() {
        return new ReadGroupClassPort.ClassSessionSource(
                1L,
                "GCS-000001",
                6L,
                "GCT-000001",
                "Yoga",
                BRANCH.id(),
                10L,
                11L,
                NOW.plusDays(2),
                NOW.plusDays(2).plusHours(1),
                20,
                0,
                ClassSessionStatus.OPEN_FOR_BOOKING,
                NOW.minusDays(1),
                NOW.minusDays(1)
        );
    }

    private static ReadGroupClassPort.ClassBookingSource classBooking(
            Long classPassId,
            String classPassCode
    ) {
        return new ReadGroupClassPort.ClassBookingSource(
                9L,
                BOOKING.id(),
                SESSION.id(),
                SESSION.code(),
                MEMBER.id(),
                classPassId,
                classPassCode,
                null,
                NOW
        );
    }

    private static ClassBookingDetail detail(String entitlementType, String classPassCode) {
        return new ClassBookingDetail(
                BOOKING.code(),
                SESSION.code(),
                MEMBER.code(),
                MEMBER.fullName(),
                classPassCode,
                entitlementType,
                ClassAttendanceStatus.BOOKED,
                null,
                NOW
        );
    }
}
