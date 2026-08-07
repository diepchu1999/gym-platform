package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingOwnedActionRequest;
import com.gym.booking.api.BookingOwnedLifecycle;
import com.gym.privateroom.application.command.PrivateRoomBookingActionCommand;
import com.gym.privateroom.application.port.in.ManagePrivateRoomBookingLifecycleUseCase;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Function;

@Service
class PrivateRoomBookingLifecycleService implements ManagePrivateRoomBookingLifecycleUseCase {
    private static final String BOOKING_TYPE = "PRIVATE_ROOM";

    private final PrivateRoomOwnedBookingSupport support;
    private final WritePrivateRoomPort writePort;
    private final BookingOwnedLifecycle bookingLifecycle;
    private final BookingDirectory bookingDirectory;
    private final PrivateRoomBookingAssembler assembler;

    PrivateRoomBookingLifecycleService(
            PrivateRoomOwnedBookingSupport support,
            WritePrivateRoomPort writePort,
            BookingOwnedLifecycle bookingLifecycle,
            BookingDirectory bookingDirectory,
            PrivateRoomBookingAssembler assembler
    ) {
        this.support = support;
        this.writePort = writePort;
        this.bookingLifecycle = bookingLifecycle;
        this.bookingDirectory = bookingDirectory;
        this.assembler = assembler;
    }

    @Override
    @Transactional
    public PrivateRoomBookingDetail checkIn(PrivateRoomBookingActionCommand command) {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = authorized(command);
        PrivateRoomStatus status = lockRoom(owned);
        if (status != PrivateRoomStatus.AVAILABLE) {
            throw DomainException.conflict(
                    "Private room must be AVAILABLE for check-in (status=" + status + ")"
            );
        }
        StaffPrincipalRef actor = support.authorize(
                owned,
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        bookingLifecycle.checkIn(request(owned, actor));
        moveRoom(owned, PrivateRoomStatus.AVAILABLE, PrivateRoomStatus.IN_USE);
        return reload(owned);
    }

    @Override
    @Transactional
    public PrivateRoomBookingDetail markNoShow(PrivateRoomBookingActionCommand command) {
        return transition(command, bookingLifecycle::markNoShow);
    }

    @Override
    @Transactional
    public PrivateRoomBookingDetail start(PrivateRoomBookingActionCommand command) {
        return transition(command, bookingLifecycle::start);
    }

    @Override
    @Transactional
    public PrivateRoomBookingDetail complete(PrivateRoomBookingActionCommand command) {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = authorized(command);
        PrivateRoomStatus status = lockRoom(owned);
        if (status != PrivateRoomStatus.IN_USE) {
            throw DomainException.conflict(
                    "Private room must be IN_USE before completion (status=" + status + ")"
            );
        }
        StaffPrincipalRef actor = support.authorize(
                owned,
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        bookingLifecycle.complete(request(owned, actor));
        moveRoom(owned, PrivateRoomStatus.IN_USE, PrivateRoomStatus.CLEANING);
        return reload(owned);
    }

    private PrivateRoomBookingDetail transition(
            PrivateRoomBookingActionCommand command,
            Function<BookingOwnedActionRequest, ?> transition
    ) {
        PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned = authorized(command);
        StaffPrincipalRef actor = support.authorize(
                owned,
                command.keycloakUserId(),
                SecurityPermission.BOOKING_MANAGE
        );
        transition.apply(request(owned, actor));
        return reload(owned);
    }

    private PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking authorized(
            PrivateRoomBookingActionCommand command
    ) {
        return support.requireOwned(command.bookingCode());
    }

    private PrivateRoomStatus lockRoom(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned
    ) {
        return writePort.lockRoom(owned.room().id())
                .orElseThrow(() -> DomainException.conflict(
                        "Private room was concurrently removed: " + owned.room().code()
                ));
    }

    private void moveRoom(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned,
            PrivateRoomStatus expected,
            PrivateRoomStatus target
    ) {
        if (writePort.updateStatus(owned.room().id(), expected, target) == 0) {
            throw DomainException.conflict(
                    "Private room status changed concurrently: " + owned.room().code()
            );
        }
    }

    private static BookingOwnedActionRequest request(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned,
            StaffPrincipalRef actor
    ) {
        return new BookingOwnedActionRequest(
                owned.booking().code(),
                BOOKING_TYPE,
                actor.id()
        );
    }

    private PrivateRoomBookingDetail reload(
            PrivateRoomOwnedBookingSupport.OwnedPrivateRoomBooking owned
    ) {
        return assembler.toDetail(
                bookingDirectory.findScheduleByCode(owned.booking().code())
                        .orElseThrow(() -> DomainException.notFound(
                                "Booking disappeared after lifecycle transition"
                        )),
                owned.ownedBooking()
        );
    }
}
