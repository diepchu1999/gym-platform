package com.gym.massage.application.service;

import com.gym.booking.api.BookingOwnedActionRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.booking.api.BookingRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.massage.application.command.MassageBookingActionCommand;
import com.gym.massage.application.port.in.ManageMassageBookingLifecycleUseCase;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingDetail;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.BranchPermissionGrant;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.function.Function;

@Service
class MassageBookingLifecycleService implements ManageMassageBookingLifecycleUseCase {
    private static final String BOOKING_TYPE = "MASSAGE";
    private static final String MASSAGE_STAFF = "MASSAGE_STAFF";

    private final MassageOwnedBookingSupport support;
    private final WriteMassagePort writePort;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final RoleDirectory roleDirectory;
    private final BranchAuthorizationService authorizationService;
    private final MassageBookingAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageBookingLifecycleService(
            MassageOwnedBookingSupport support,
            WriteMassagePort writePort,
            BookingOwnedLifecycle bookingLifecycle,
            RoleDirectory roleDirectory,
            BranchAuthorizationService authorizationService,
            MassageBookingAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.support = support;
        this.writePort = writePort;
        this.bookingLifecycle = bookingLifecycle;
        this.roleDirectory = roleDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageBookingDetail checkIn(MassageBookingActionCommand command) {
        MassageOwnedBookingSupport.OwnedMassageBooking owned = support.requireOwned(
                command.bookingCode()
        );
        BranchPermissionGrant grant = authorize(owned, command.keycloakUserId());
        MassageRoomStatus roomStatus = lockRoom(owned);
        if (roomStatus != MassageRoomStatus.AVAILABLE) {
            throw DomainException.conflict(
                    "Massage room must be AVAILABLE for check-in (status="
                            + roomStatus
                            + ")"
            );
        }
        BookingRef transitioned = bookingLifecycle.checkIn(request(owned, grant));
        recordTransition(owned, transitioned, "MassageBookingCheckedIn");
        return reload(transitioned.code());
    }

    @Override
    @Transactional
    public MassageBookingDetail markNoShow(MassageBookingActionCommand command) {
        return transition(command, bookingLifecycle::markNoShow, "MassageBookingNoShow");
    }

    @Override
    @Transactional
    public MassageBookingDetail start(MassageBookingActionCommand command) {
        return transition(command, bookingLifecycle::start, "MassageBookingStarted");
    }

    @Override
    @Transactional
    public MassageBookingDetail complete(MassageBookingActionCommand command) {
        MassageOwnedBookingSupport.OwnedMassageBooking owned = support.requireOwned(
                command.bookingCode()
        );
        BranchPermissionGrant grant = authorize(owned, command.keycloakUserId());
        MassageRoomStatus roomStatus = lockRoom(owned);
        if (roomStatus != MassageRoomStatus.AVAILABLE) {
            throw DomainException.conflict(
                    "Massage room must be AVAILABLE before completion (status="
                            + roomStatus
                            + ")"
            );
        }
        BookingRef transitioned = bookingLifecycle.complete(request(owned, grant));
        if (writePort.updateRoomStatus(
                owned.room().id(),
                MassageRoomStatus.AVAILABLE,
                MassageRoomStatus.CLEANING
        ) == 0) {
            throw DomainException.conflict(
                    "Massage room status changed concurrently: " + owned.room().code()
            );
        }
        recordTransition(owned, transitioned, "MassageBookingCompleted");
        return reload(transitioned.code());
    }

    private MassageBookingDetail transition(
            MassageBookingActionCommand command,
            Function<BookingOwnedActionRequest, BookingRef> action,
            String eventType
    ) {
        MassageOwnedBookingSupport.OwnedMassageBooking owned = support.requireOwned(
                command.bookingCode()
        );
        BranchPermissionGrant grant = authorize(owned, command.keycloakUserId());
        BookingRef transitioned = action.apply(request(owned, grant));
        recordTransition(owned, transitioned, eventType);
        return reload(transitioned.code());
    }

    private BranchPermissionGrant authorize(
            MassageOwnedBookingSupport.OwnedMassageBooking owned,
            String keycloakUserId
    ) {
        BranchPermissionGrant grant = authorizationService.requireBranchPermissionGrant(
                keycloakUserId,
                owned.branch().code(),
                SecurityPermission.MASSAGE_ATTENDANCE_MANAGE
        );
        RoleRef massageStaffRole = roleDirectory.findRefByCode(MASSAGE_STAFF)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + MASSAGE_STAFF
                ));
        if (grant.isGrantedOnlyBy(massageStaffRole.id())
                && grant.staff().id() != owned.ownedBooking().massageStaffId()) {
            throw DomainException.forbidden(
                    "Massage staff may manage attendance only for their own bookings"
            );
        }
        return grant;
    }

    private MassageRoomStatus lockRoom(
            MassageOwnedBookingSupport.OwnedMassageBooking owned
    ) {
        return writePort.lockRoom(owned.room().id())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage room was concurrently removed: " + owned.room().code()
                ));
    }

    private static BookingOwnedActionRequest request(
            MassageOwnedBookingSupport.OwnedMassageBooking owned,
            BranchPermissionGrant grant
    ) {
        return new BookingOwnedActionRequest(
                owned.booking().code(),
                BOOKING_TYPE,
                grant.staff().id()
        );
    }

    private MassageBookingDetail reload(String bookingCode) {
        MassageOwnedBookingSupport.OwnedMassageBooking current = support.requireOwned(
                bookingCode
        );
        return assembler.toDetail(current.booking(), current.ownedBooking());
    }

    private void recordTransition(
            MassageOwnedBookingSupport.OwnedMassageBooking owned,
            BookingRef booking,
            String eventType
    ) {
        outboxRecorder.record(
                "massage_booking",
                owned.ownedBooking().id(),
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", booking.code(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }
}
