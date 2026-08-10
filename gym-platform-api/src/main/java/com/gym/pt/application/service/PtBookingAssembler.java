package com.gym.pt.application.service;

import com.gym.booking.api.BookingScheduleRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class PtBookingAssembler {
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;

    PtBookingAssembler(
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory
    ) {
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
    }

    PtBookingDetail toDetail(
            BookingScheduleRef booking,
            ReadPtPort.PtBookingSource ptBooking
    ) {
        MemberRef member = memberDirectory.findRefById(booking.memberId())
                .orElseThrow(() -> DomainException.conflict(
                        "PT booking member no longer exists: " + booking.code()
                ));
        BranchRef branch = branchDirectory.findRefById(booking.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "PT booking branch no longer exists: " + booking.code()
                ));
        return new PtBookingDetail(
                booking.code(),
                booking.status(),
                member.code(),
                branch.code(),
                ptBooking.trainerCode(),
                ptBooking.trainerTierCode(),
                ptBooking.ptSessionPassCode(),
                booking.startTime(),
                booking.endTime(),
                ptBooking.completedByTrainerAt(),
                ptBooking.entitlementRestoredAt()
        );
    }
}
