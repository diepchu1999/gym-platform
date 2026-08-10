package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedActionRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.PtBookingActionCommand;
import com.gym.pt.application.port.in.ManagePtBookingLifecycleUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.function.Function;

@Service
class PtBookingLifecycleService implements ManagePtBookingLifecycleUseCase {
    private static final String BOOKING_TYPE = "PT";

    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final BookingDirectory bookingDirectory;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final PtBookingAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PtBookingLifecycleService(
            ReadPtPort readPort,
            WritePtPort writePort,
            BookingDirectory bookingDirectory,
            BookingOwnedLifecycle bookingLifecycle,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            PtBookingAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingDirectory = bookingDirectory;
        this.bookingLifecycle = bookingLifecycle;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PtBookingDetail checkIn(PtBookingActionCommand command) {
        return manage(command, SecurityPermission.BOOKING_MANAGE, bookingLifecycle::checkIn, false);
    }

    @Override
    @Transactional
    public PtBookingDetail markNoShow(PtBookingActionCommand command) {
        return manage(
                command,
                SecurityPermission.BOOKING_MANAGE,
                bookingLifecycle::markNoShow,
                false
        );
    }

    @Override
    @Transactional
    public PtBookingDetail start(PtBookingActionCommand command) {
        return manage(command, SecurityPermission.BOOKING_MANAGE, bookingLifecycle::start, false);
    }

    @Override
    @Transactional
    public PtBookingDetail complete(PtBookingActionCommand command) {
        return manage(
                command,
                SecurityPermission.BOOKING_MANAGE,
                bookingLifecycle::complete,
                true
        );
    }

    @Override
    @Transactional
    public PtBookingDetail startOwn(PtBookingActionCommand command) {
        return manageOwn(command, bookingLifecycle::start, false);
    }

    @Override
    @Transactional
    public PtBookingDetail completeOwn(PtBookingActionCommand command) {
        return manageOwn(command, bookingLifecycle::complete, true);
    }

    private PtBookingDetail manage(
            PtBookingActionCommand command,
            SecurityPermission permission,
            Function<BookingOwnedActionRequest, BookingRef> action,
            boolean marksCompletion
    ) {
        OwnedPtBooking owned = requireOwned(command.bookingCode());
        BranchRef branch = requireBranch(owned.booking());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                permission
        );
        return transition(owned, actor.id(), action, marksCompletion);
    }

    private PtBookingDetail manageOwn(
            PtBookingActionCommand command,
            Function<BookingOwnedActionRequest, BookingRef> action,
            boolean marksCompletion
    ) {
        OwnedPtBooking owned = requireOwned(command.bookingCode());
        BranchRef branch = requireBranch(owned.booking());
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_MANAGE_OWN
        );
        ReadPtPort.TrainerProfileSource trainer = readPort.findTrainerByCode(
                        owned.ptBooking().trainerCode()
                )
                .orElseThrow(() -> DomainException.conflict(
                        "Trainer profile no longer exists: "
                                + owned.ptBooking().trainerCode()
                ));
        if (actor.id() != trainer.staffId()) {
            throw DomainException.forbidden(
                    "Personal trainers may manage only their own PT bookings"
            );
        }
        return transition(owned, actor.id(), action, marksCompletion);
    }

    private PtBookingDetail transition(
            OwnedPtBooking owned,
            long actorId,
            Function<BookingOwnedActionRequest, BookingRef> action,
            boolean marksCompletion
    ) {
        BookingRef transitioned = action.apply(
                new BookingOwnedActionRequest(
                        owned.booking().code(),
                        BOOKING_TYPE,
                        actorId
                )
        );
        OffsetDateTime completedAt = null;
        if (marksCompletion) {
            completedAt = OffsetDateTime.now(clock);
            if (writePort.markCompletedByTrainer(transitioned.id(), completedAt) == 0) {
                throw DomainException.conflict(
                        "PT booking was already marked completed: " + transitioned.code()
                );
            }
            outboxRecorder.record(
                    "pt_booking",
                    owned.ptBooking().id(),
                    "PtSessionCompleted",
                    Map.of(
                            "eventVersion", 1,
                            "bookingCode", transitioned.code(),
                            "trainerCode", owned.ptBooking().trainerCode(),
                            "completedAt", completedAt.toString()
                    )
            );
        }
        return reload(transitioned.code());
    }

    private PtBookingDetail reload(String bookingCode) {
        OwnedPtBooking current = requireOwned(bookingCode);
        return assembler.toDetail(current.booking(), current.ptBooking());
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

    private BranchRef requireBranch(BookingScheduleRef booking) {
        return branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "PT booking branch no longer exists: " + booking.code()
                ));
    }

    private record OwnedPtBooking(
            BookingScheduleRef booking,
            ReadPtPort.PtBookingSource ptBooking
    ) {
    }
}
