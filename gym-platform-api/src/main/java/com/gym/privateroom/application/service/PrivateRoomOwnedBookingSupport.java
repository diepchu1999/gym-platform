package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Component;

@Component
class PrivateRoomOwnedBookingSupport {
    private static final String BOOKING_TYPE = "PRIVATE_ROOM";

    private final ReadPrivateRoomPort readPort;
    private final BookingDirectory bookingDirectory;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;

    PrivateRoomOwnedBookingSupport(
            ReadPrivateRoomPort readPort,
            BookingDirectory bookingDirectory,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.readPort = readPort;
        this.bookingDirectory = bookingDirectory;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
    }

    OwnedPrivateRoomBooking requireOwned(String bookingCode) {
        BookingScheduleRef booking = bookingDirectory.findScheduleByCode(bookingCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + bookingCode
                ));
        if (!BOOKING_TYPE.equals(booking.type())) {
            throw DomainException.validation(
                    "Booking is not owned by the private-room module"
            );
        }
        ReadPrivateRoomPort.PrivateRoomBookingSource owned = readPort
                .findBookingByBookingId(booking.id())
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the private-room module"
                ));
        ReadPrivateRoomPort.PrivateRoomSource room = readPort.findById(
                        owned.privateRoomId()
                )
                .orElseThrow(() -> DomainException.conflict(
                        "Private room no longer exists for booking: " + booking.code()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room booking branch no longer exists: " + booking.code()
                ));
        return new OwnedPrivateRoomBooking(booking, owned, room, branch);
    }

    StaffPrincipalRef authorize(
            OwnedPrivateRoomBooking owned,
            String keycloakUserId,
            SecurityPermission permission
    ) {
        return authorizationService.requireBranchPermission(
                keycloakUserId,
                owned.branch().code(),
                permission
        );
    }

    record OwnedPrivateRoomBooking(
            BookingScheduleRef booking,
            ReadPrivateRoomPort.PrivateRoomBookingSource ownedBooking,
            ReadPrivateRoomPort.PrivateRoomSource room,
            BranchRef branch
    ) {
    }
}
