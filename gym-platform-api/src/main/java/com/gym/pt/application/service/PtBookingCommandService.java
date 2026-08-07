package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingResourceRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.booking.api.ConfirmedBookingRequest;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CreatePtBookingCommand;
import com.gym.pt.application.port.in.CreatePtBookingUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.pt.domain.PtSessionPass;
import com.gym.pt.domain.PtSessionPassStatus;
import com.gym.pt.domain.PtSessionPeriodPolicy;
import com.gym.pt.domain.PtTierEligibilityPolicy;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class PtBookingCommandService implements CreatePtBookingUseCase {
    private static final String BOOKING_TYPE = "PT";
    private static final String RESOURCE_TYPE = "TRAINER";
    private static final String QUOTA_TYPE = "PT_SESSION";

    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final PtTrainerBookingValidator trainerValidator;
    private final BookingProvisioning bookingProvisioning;
    private final BookingDirectory bookingDirectory;
    private final BranchAuthorizationService authorizationService;
    private final PtBookingAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PtBookingCommandService(
            ReadPtPort readPort,
            WritePtPort writePort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            PtTrainerBookingValidator trainerValidator,
            BookingProvisioning bookingProvisioning,
            BookingDirectory bookingDirectory,
            BranchAuthorizationService authorizationService,
            PtBookingAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.trainerValidator = trainerValidator;
        this.bookingProvisioning = bookingProvisioning;
        this.bookingDirectory = bookingDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PtBookingDetail handle(CreatePtBookingCommand command) {
        ReadPtPort.TrainerProfileSource trainer = requireTrainer(command.trainerCode());
        BranchRef branch = requireBookingBranch(command.branchCode(), trainer);
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.BOOKING_MANAGE
        );
        trainerValidator.requireBookable(trainer, branch.id());
        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        OffsetDateTime endTime = PtSessionPeriodPolicy.requireAvailable(
                command.startTime(),
                trainerValidator.availability(trainer.id())
        );
        OffsetDateTime now = OffsetDateTime.now(clock);
        PtSessionPass pass = requireUsablePass(
                command.ptSessionPassCode(),
                member.id(),
                now
        );
        requireTierOrGrandfather(pass, trainer);
        if (writePort.consumeSessionPass(
                pass.id(),
                member.id(),
                trainer.trainerTierId(),
                trainer.id(),
                now
        ) == 0) {
            throw DomainException.conflict(
                    "PT session pass was concurrently consumed or is no longer eligible"
            );
        }

        BookingRef booking = bookingProvisioning.createConfirmedWithEntitlement(
                new ConfirmedBookingRequest(
                        BOOKING_TYPE,
                        member.id(),
                        branch.id(),
                        command.startTime(),
                        endTime,
                        List.of(new BookingResourceRef(RESOURCE_TYPE, trainer.id())),
                        QUOTA_TYPE,
                        BigDecimal.ONE,
                        actor.id()
                )
        );
        WritePtPort.InsertedPtBooking inserted = writePort.insertPtBooking(
                new WritePtPort.NewPtBooking(
                        booking.id(),
                        trainer.id(),
                        pass.id(),
                        trainer.trainerTierId(),
                        Math.toIntExact(PtSessionPeriodPolicy.SESSION_DURATION.toMinutes()),
                        BigDecimal.ZERO,
                        trainer.currency()
                )
        );
        outboxRecorder.record(
                "pt_booking",
                inserted.id(),
                "PtBookingCreated",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", booking.code(),
                        "trainerCode", trainer.code(),
                        "trainerTierCode", trainer.trainerTierCode(),
                        "ptSessionPassCode", pass.code(),
                        "createdAt", now.toString()
                )
        );
        return assembler.toDetail(
                requireBooking(booking.code()),
                requirePtBooking(booking.id())
        );
    }

    private ReadPtPort.TrainerProfileSource requireTrainer(String code) {
        return readPort.findTrainerByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer profile not found: " + code
                ));
    }

    private BranchRef requireBookingBranch(
            String branchCode,
            ReadPtPort.TrainerProfileSource trainer
    ) {
        BranchRef branch = branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + branchCode
                ));
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        if (trainer.branchId() != branch.id()) {
            throw DomainException.validation(
                    "Trainer " + trainer.code() + " is not assigned to branch " + branch.code()
            );
        }
        return branch;
    }

    private PtSessionPass requireUsablePass(
            String code,
            long memberId,
            OffsetDateTime now
    ) {
        PtSessionPass pass = readPort.findSessionPassByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "ptSessionPassCode not found: " + code
                ));
        if (pass.memberId() != memberId) {
            throw DomainException.validation("PT session pass belongs to another member");
        }
        if (pass.status() != PtSessionPassStatus.ACTIVE
                || pass.remainingSessions() <= 0
                || now.isBefore(pass.validFrom())
                || !now.isBefore(pass.validTo())) {
            throw DomainException.validation(
                    "PT session pass is inactive, exhausted, or outside its validity period"
            );
        }
        return pass;
    }

    private void requireTierOrGrandfather(
            PtSessionPass pass,
            ReadPtPort.TrainerProfileSource trainer
    ) {
        boolean completedWithTrainer = pass.trainerTierScopeId() != trainer.trainerTierId()
                && readPort.hasCompletedSession(pass.id(), trainer.id());
        PtTierEligibilityPolicy.requireEligible(
                pass,
                trainer.trainerTierId(),
                trainer.code(),
                trainer.trainerTierName(),
                completedWithTrainer
        );
    }

    private BookingScheduleRef requireBooking(String code) {
        return bookingDirectory.findScheduleByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Created booking could not be reloaded: " + code
                ));
    }

    private ReadPtPort.PtBookingSource requirePtBooking(long bookingId) {
        return readPort.findPtBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.notFound(
                        "Created PT booking could not be reloaded"
                ));
    }
}
