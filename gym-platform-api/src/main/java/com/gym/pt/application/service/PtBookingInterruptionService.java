package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingInterruptionRef;
import com.gym.booking.api.BookingOwnedInterruption;
import com.gym.booking.api.BookingOwnedInterruptionRequest;
import com.gym.booking.api.BookingOwnedResourceReassignmentRequest;
import com.gym.booking.api.BookingResourceReassignmentRef;
import com.gym.booking.api.BookingResourceRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.InterruptPtBookingCommand;
import com.gym.pt.application.command.ReassignPtTrainerCommand;
import com.gym.pt.application.port.in.ManagePtBookingInterruptionUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.pt.application.view.PtBookingInterruptionDetail;
import com.gym.pt.domain.PtSessionPass;
import com.gym.pt.domain.PtSessionPeriodPolicy;
import com.gym.pt.domain.PtTierEligibilityPolicy;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class PtBookingInterruptionService implements ManagePtBookingInterruptionUseCase {
    private static final String BOOKING_TYPE = "PT";
    private static final String RESOURCE_TYPE = "TRAINER";
    private static final String TRAINER_EMERGENCY = "TRAINER_EMERGENCY";

    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final BookingDirectory bookingDirectory;
    private final BookingOwnedInterruption bookingInterruption;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final PtTrainerBookingValidator trainerValidator;
    private final PtBookingAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PtBookingInterruptionService(
            ReadPtPort readPort,
            WritePtPort writePort,
            BookingDirectory bookingDirectory,
            BookingOwnedInterruption bookingInterruption,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            PtTrainerBookingValidator trainerValidator,
            PtBookingAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingDirectory = bookingDirectory;
        this.bookingInterruption = bookingInterruption;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.trainerValidator = trainerValidator;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PtBookingInterruptionDetail interrupt(InterruptPtBookingCommand command) {
        OwnedPtBooking owned = requireOwned(command.bookingCode());
        StaffPrincipalRef actor = requireManager(
                command.keycloakUserId(),
                owned.booking()
        );
        BookingInterruptionRef interrupted = bookingInterruption.interrupt(
                new BookingOwnedInterruptionRequest(
                        owned.booking().code(),
                        BOOKING_TYPE,
                        command.reason(),
                        actor.id()
                )
        );
        return new PtBookingInterruptionDetail(
                interrupted.interruptionCode(),
                interrupted.bookingCode(),
                interrupted.status(),
                interrupted.resolution(),
                interrupted.approvalStatus(),
                interrupted.restorationEligible(),
                interrupted.refundEligible(),
                interrupted.quotaRestorationEligible()
        );
    }

    @Override
    @Transactional
    public PtBookingDetail reassignTrainer(ReassignPtTrainerCommand command) {
        OwnedPtBooking owned = requireOwned(command.bookingCode());
        StaffPrincipalRef actor = requireManager(
                command.keycloakUserId(),
                owned.booking()
        );
        ReadPtPort.TrainerProfileSource replacement = readPort.findTrainerByCode(
                        command.replacementTrainerCode()
                )
                .orElseThrow(() -> DomainException.notFound(
                        "Replacement trainer not found: " + command.replacementTrainerCode()
                ));
        if (replacement.id() == owned.ptBooking().trainerId()) {
            throw DomainException.validation(
                    "replacementTrainerCode must identify a different trainer"
            );
        }
        if (replacement.branchId() != owned.booking().branchId()) {
            throw DomainException.validation(
                    "Replacement trainer must belong to the booking branch"
            );
        }
        trainerValidator.requireBookable(replacement, owned.booking().branchId());
        OffsetDateTime now = OffsetDateTime.now(clock);
        PtSessionPeriodPolicy.requireAvailablePeriod(
                now,
                owned.booking().endTime(),
                trainerValidator.availability(replacement.id())
        );
        PtSessionPass pass = readPort.findSessionPassByCode(
                        owned.ptBooking().ptSessionPassCode()
                )
                .orElseThrow(() -> DomainException.conflict(
                        "PT session pass no longer exists: "
                                + owned.ptBooking().ptSessionPassCode()
                ));
        boolean completedWithReplacement = pass.trainerTierScopeId()
                        != replacement.trainerTierId()
                && readPort.hasCompletedSession(pass.id(), replacement.id());
        PtTierEligibilityPolicy.requireEligible(
                pass,
                replacement.trainerTierId(),
                replacement.code(),
                replacement.trainerTierName(),
                completedWithReplacement
        );

        BookingResourceReassignmentRef reassigned = bookingInterruption.reassignResource(
                new BookingOwnedResourceReassignmentRequest(
                        owned.booking().code(),
                        BOOKING_TYPE,
                        TRAINER_EMERGENCY,
                        new BookingResourceRef(
                                RESOURCE_TYPE,
                                owned.ptBooking().trainerId()
                        ),
                        new BookingResourceRef(RESOURCE_TYPE, replacement.id()),
                        actor.id()
                )
        );
        if (writePort.reassignPtBookingTrainer(
                reassigned.bookingId(),
                owned.ptBooking().trainerId(),
                replacement.id(),
                replacement.trainerTierId()
        ) == 0) {
            throw DomainException.conflict(
                    "PT booking trainer changed concurrently: " + reassigned.bookingCode()
            );
        }
        outboxRecorder.record(
                "pt_booking",
                owned.ptBooking().id(),
                "PtBookingTrainerReassigned",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", reassigned.bookingCode(),
                        "previousTrainerCode", owned.ptBooking().trainerCode(),
                        "replacementTrainerCode", replacement.code(),
                        "interruptionCode", reassigned.interruptionCode(),
                        "reassignedAt", now.toString()
                )
        );
        OwnedPtBooking current = requireOwned(reassigned.bookingCode());
        return assembler.toDetail(current.booking(), current.ptBooking());
    }

    private StaffPrincipalRef requireManager(
            String keycloakUserId,
            BookingScheduleRef booking
    ) {
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "PT booking branch no longer exists: " + booking.code()
                ));
        return authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.BOOKING_MANAGE
        );
    }

    private OwnedPtBooking requireOwned(String bookingCode) {
        BookingScheduleRef booking = bookingDirectory.findScheduleByCode(bookingCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + bookingCode
                ));
        if (!BOOKING_TYPE.equals(booking.type())) {
            throw DomainException.validation("Booking is not owned by the PT module");
        }
        ReadPtPort.PtBookingSource ptBooking = readPort.findPtBookingByBookingId(booking.id())
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the PT module"
                ));
        return new OwnedPtBooking(booking, ptBooking);
    }

    private record OwnedPtBooking(
            BookingScheduleRef booking,
            ReadPtPort.PtBookingSource ptBooking
    ) {
    }
}
