package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class MassageOwnedBookingSupport {
    private static final String BOOKING_TYPE = "MASSAGE";

    private final ReadMassagePort readPort;
    private final BookingDirectory bookingDirectory;
    private final BranchDirectory branchDirectory;

    MassageOwnedBookingSupport(
            ReadMassagePort readPort,
            BookingDirectory bookingDirectory,
            BranchDirectory branchDirectory
    ) {
        this.readPort = readPort;
        this.bookingDirectory = bookingDirectory;
        this.branchDirectory = branchDirectory;
    }

    OwnedMassageBooking requireOwned(String bookingCode) {
        BookingScheduleRef booking = bookingDirectory.findScheduleByCode(bookingCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + bookingCode
                ));
        if (!BOOKING_TYPE.equals(booking.type())) {
            throw DomainException.validation("Booking is not owned by the massage module");
        }
        ReadMassagePort.MassageBookingSource owned = readPort
                .findBookingByBookingId(booking.id())
                .orElseThrow(() -> DomainException.validation(
                        "Booking is not owned by the massage module"
                ));
        ReadMassagePort.MassageRoomSource room = readPort.findRoomById(owned.roomId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage room no longer exists for booking: " + booking.code()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage booking branch no longer exists: " + booking.code()
                ));
        return new OwnedMassageBooking(booking, owned, room, branch);
    }

    record OwnedMassageBooking(
            BookingScheduleRef booking,
            ReadMassagePort.MassageBookingSource ownedBooking,
            ReadMassagePort.MassageRoomSource room,
            BranchRef branch
    ) {
    }
}
