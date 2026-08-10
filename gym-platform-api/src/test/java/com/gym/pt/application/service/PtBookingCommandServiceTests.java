package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CreatePtBookingCommand;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.pt.domain.PtSessionPass;
import com.gym.pt.domain.PtSessionPassStatus;
import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PtBookingCommandServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");
    private static final OffsetDateTime START = OffsetDateTime.parse(
            "2026-08-10T10:00:00+07:00"
    );
    private static final BranchRef BRANCH = new BranchRef(1L, "BR-PT", "PT Branch", true);
    private static final MemberRef MEMBER = new MemberRef(
            2L,
            "MEM-PT",
            "Member",
            "0900000000",
            1L,
            MemberStatus.ACTIVE
    );
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            3L,
            4L,
            "STF-ADMIN",
            "Admin"
    );
    private static final ReadPtPort.TrainerProfileSource TRAINER =
            new ReadPtPort.TrainerProfileSource(
                    5L,
                    "PTR-000001",
                    6L,
                    BRANCH.id(),
                    7L,
                    "PTT-000002",
                    "Premium",
                    "Strength",
                    BigDecimal.ZERO,
                    "VND",
                    TrainerProfileStatus.ACTIVE,
                    NOW,
                    NOW
            );

    private ReadPtPort readPort;
    private WritePtPort writePort;
    private BookingProvisioning bookingProvisioning;
    private PtBookingCommandService service;
    private PtBookingDetail expectedDetail;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPtPort.class);
        writePort = mock(WritePtPort.class);
        MemberDirectory memberDirectory = mock(MemberDirectory.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        bookingProvisioning = mock(BookingProvisioning.class);
        BookingDirectory bookingDirectory = mock(BookingDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        PtTrainerBookingValidator validator = mock(PtTrainerBookingValidator.class);
        PtBookingAssembler assembler = mock(PtBookingAssembler.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new PtBookingCommandService(
                readPort,
                writePort,
                memberDirectory,
                branchDirectory,
                validator,
                bookingProvisioning,
                bookingDirectory,
                authorizationService,
                assembler,
                outboxRecorder,
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );

        when(readPort.findTrainerByCode(TRAINER.code())).thenReturn(Optional.of(TRAINER));
        when(branchDirectory.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(ACTOR);
        when(memberDirectory.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(validator.availability(TRAINER.id())).thenReturn(List.of(
                TrainerAvailabilityWindow.from(1, "06:00", "22:00")
        ));
        when(bookingProvisioning.createConfirmedWithEntitlement(any()))
                .thenReturn(new BookingRef(20L, "BKG-000001", "CONFIRMED"));
        when(writePort.insertPtBooking(any()))
                .thenReturn(new WritePtPort.InsertedPtBooking(30L));
        BookingScheduleRef booking = new BookingScheduleRef(
                20L,
                "BKG-000001",
                "PT",
                MEMBER.id(),
                BRANCH.id(),
                START,
                START.plusMinutes(90),
                "CONFIRMED"
        );
        ReadPtPort.PtBookingSource ptBooking = new ReadPtPort.PtBookingSource(
                30L,
                booking.id(),
                TRAINER.id(),
                TRAINER.code(),
                TRAINER.trainerTierId(),
                TRAINER.trainerTierCode(),
                TRAINER.trainerTierName(),
                9L,
                "PTP-000001",
                MEMBER.id(),
                null,
                null,
                NOW
        );
        expectedDetail = mock(PtBookingDetail.class);
        when(bookingDirectory.findScheduleByCode(booking.code()))
                .thenReturn(Optional.of(booking));
        when(readPort.findPtBookingByBookingId(booking.id()))
                .thenReturn(Optional.of(ptBooking));
        when(assembler.toDetail(booking, ptBooking)).thenReturn(expectedDetail);
    }

    @Test
    void matchingTierConsumesPassBeforeCreatingBookingAndOwnership() {
        PtSessionPass pass = pass(TRAINER.trainerTierId());
        when(readPort.findSessionPassByCode(pass.code())).thenReturn(Optional.of(pass));
        when(writePort.consumeSessionPass(anyLong(), anyLong(), anyLong(), anyLong(), any()))
                .thenReturn(1);

        PtBookingDetail result = service.handle(command(pass.code()));

        assertSame(expectedDetail, result);
        InOrder order = inOrder(writePort, bookingProvisioning);
        order.verify(writePort).consumeSessionPass(
                pass.id(),
                MEMBER.id(),
                TRAINER.trainerTierId(),
                TRAINER.id(),
                NOW
        );
        order.verify(bookingProvisioning).createConfirmedWithEntitlement(any());
        order.verify(writePort).insertPtBooking(any());
        verify(readPort, never()).hasCompletedSession(anyLong(), anyLong());
    }

    @Test
    void promotedTrainerAcceptsOldTierPassOnlyAfterCompletedSession() {
        PtSessionPass pass = pass(99L);
        when(readPort.findSessionPassByCode(pass.code())).thenReturn(Optional.of(pass));
        when(readPort.hasCompletedSession(pass.id(), TRAINER.id())).thenReturn(true);
        when(writePort.consumeSessionPass(anyLong(), anyLong(), anyLong(), anyLong(), any()))
                .thenReturn(1);

        service.handle(command(pass.code()));

        verify(writePort).consumeSessionPass(
                pass.id(),
                MEMBER.id(),
                TRAINER.trainerTierId(),
                TRAINER.id(),
                NOW
        );
    }

    @Test
    void lastSessionRaceLoserDoesNotCreateBooking() {
        PtSessionPass pass = pass(TRAINER.trainerTierId());
        when(readPort.findSessionPassByCode(pass.code())).thenReturn(Optional.of(pass));
        when(writePort.consumeSessionPass(anyLong(), anyLong(), anyLong(), anyLong(), any()))
                .thenReturn(0);

        assertThrows(DomainException.class, () -> service.handle(command(pass.code())));

        verify(bookingProvisioning, never()).createConfirmedWithEntitlement(any());
        verify(writePort, never()).insertPtBooking(any());
    }

    private static CreatePtBookingCommand command(String passCode) {
        return CreatePtBookingCommand.from(
                MEMBER.code(),
                BRANCH.code(),
                TRAINER.code(),
                passCode,
                START.toString(),
                "subject"
        );
    }

    private static PtSessionPass pass(long tierId) {
        return new PtSessionPass(
                9L,
                "PTP-000001",
                MEMBER.id(),
                tierId,
                "PTT-OLD",
                "Standard",
                10,
                1,
                NOW.minusDays(1),
                NOW.plusDays(30),
                PtSessionPassStatus.ACTIVE
        );
    }
}
