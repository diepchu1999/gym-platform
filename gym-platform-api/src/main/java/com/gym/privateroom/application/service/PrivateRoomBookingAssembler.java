package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class PrivateRoomBookingAssembler {
    private final ReadPrivateRoomPort readPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;

    PrivateRoomBookingAssembler(
            ReadPrivateRoomPort readPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory
    ) {
        this.readPort = readPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
    }

    PrivateRoomBookingDetail toDetail(
            BookingScheduleRef booking,
            ReadPrivateRoomPort.PrivateRoomBookingSource ownedBooking
    ) {
        MemberRef member = memberDirectory.findRefById(ownedBooking.memberId())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room booking member no longer exists: " + booking.code()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room booking branch no longer exists: " + booking.code()
                ));
        ReadPrivateRoomPort.PrivateRoomSource room = readPort.findById(
                        ownedBooking.privateRoomId()
                )
                .orElseThrow(() -> DomainException.conflict(
                        "Private room no longer exists for booking: " + booking.code()
                ));
        String reservationStatus = readPort.findReservationByBookingId(booking.id())
                .map(reservation -> reservation.status().name())
                .orElse(null);
        return new PrivateRoomBookingDetail(
                booking.code(),
                member.code(),
                room.code(),
                branch.code(),
                booking.startTime(),
                booking.endTime(),
                booking.status(),
                ownedBooking.durationMinutes(),
                ownedBooking.quotaMinutes(),
                ownedBooking.paidMinutes(),
                ownedBooking.paidAmount(),
                ownedBooking.hourlyPriceSnapshot(),
                ownedBooking.currency(),
                ownedBooking.paymentHoldExpiresAt(),
                reservationStatus
        );
    }
}
