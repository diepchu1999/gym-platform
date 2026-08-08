package com.gym.massage.application.service;

import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.view.MassageBookingDetail;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

@Component
class MassageBookingAssembler {
    private final ReadMassagePort readPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;

    MassageBookingAssembler(
            ReadMassagePort readPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory
    ) {
        this.readPort = readPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
    }

    MassageBookingDetail toDetail(
            BookingScheduleRef booking,
            ReadMassagePort.MassageBookingSource owned
    ) {
        MemberRef member = memberDirectory.findRefById(booking.memberId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage booking member no longer exists: " + booking.code()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage booking branch no longer exists: " + booking.code()
                ));
        ReadMassagePort.MassageServiceSource service = readPort.findServiceById(
                        owned.serviceId()
                )
                .orElseThrow(() -> DomainException.conflict(
                        "Massage service no longer exists for booking: " + booking.code()
                ));
        ReadMassagePort.MassageRoomSource room = readPort.findRoomById(owned.roomId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage room no longer exists for booking: " + booking.code()
                ));
        StaffRef staff = staffDirectory.findRefById(owned.massageStaffId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage staff no longer exists for booking: " + booking.code()
                ));
        return new MassageBookingDetail(
                booking.code(),
                member.code(),
                branch.code(),
                service.code(),
                service.name(),
                room.code(),
                staff.employeeCode(),
                staff.fullName(),
                booking.startTime(),
                booking.endTime(),
                booking.status(),
                owned.freeQuotaUsed(),
                owned.paidAmount(),
                owned.currency(),
                owned.freeQuotaRestoredAt() != null
        );
    }
}
