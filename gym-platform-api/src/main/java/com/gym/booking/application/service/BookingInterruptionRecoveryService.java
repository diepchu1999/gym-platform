package com.gym.booking.application.service;

import com.gym.booking.api.BookingInterruptionRecovery;
import com.gym.booking.api.BookingInterruptionRecoveryRef;
import com.gym.booking.api.GroupInterruptionRecoverySummaryRef;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.port.out.WriteBookingInterruptionPort;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.List;

@Service
class BookingInterruptionRecoveryService implements BookingInterruptionRecovery {
    private static final String PENDING = "PENDING_APPROVAL";
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";

    private final ReadBookingPort readPort;
    private final WriteBookingInterruptionPort writePort;

    BookingInterruptionRecoveryService(
            ReadBookingPort readPort,
            WriteBookingInterruptionPort writePort
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingInterruptionRecoveryRef> findByCode(String interruptionCode) {
        return readPort.findInterruptionByCode(
                Validations.requireText(interruptionCode, "interruptionCode")
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingInterruptionRecoveryRef> findByGroupIncidentCode(String incidentCode) {
        return readPort.findInterruptionsByGroupIncident(
                Validations.requireText(incidentCode, "incidentCode")
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GroupInterruptionRecoverySummaryRef> findGroupPage(
            long branchId,
            String approvalStatus,
            int page,
            int size
    ) {
        return readPort.findGroupInterruptionPage(
                branchId,
                approvalStatus,
                page,
                size
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookingInterruptionRecoveryRef> findPage(
            long branchId,
            String approvalStatus,
            int page,
            int size
    ) {
        return readPort.findInterruptionPage(branchId, approvalStatus, page, size);
    }

    @Override
    @Transactional
    public ReviewResult approve(
            String interruptionCode,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt
    ) {
        return review(interruptionCode, reviewerStaffId, reason, reviewedAt, APPROVED);
    }

    @Override
    @Transactional
    public ReviewResult reject(
            String interruptionCode,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt
    ) {
        return review(interruptionCode, reviewerStaffId, reason, reviewedAt, REJECTED);
    }

    private ReviewResult review(
            String interruptionCode,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt,
            String target
    ) {
        String code = Validations.requireText(interruptionCode, "interruptionCode");
        String normalizedReason = Validations.requireText(reason, "reason");
        if (reviewerStaffId <= 0) {
            throw DomainException.validation("reviewerStaffId must be positive");
        }
        if (reviewedAt == null) {
            throw DomainException.validation("reviewedAt is required");
        }
        boolean claimed = writePort.review(
                code,
                PENDING,
                target,
                reviewerStaffId,
                normalizedReason,
                reviewedAt
        ) == 1;
        BookingInterruptionRecoveryRef current = readPort.findInterruptionByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Booking interruption not found: " + code
                ));
        if (claimed || target.equals(current.approvalStatus())) {
            return new ReviewResult(current, claimed);
        }
        throw DomainException.conflict(
                "Booking interruption " + code + " is already " + current.approvalStatus()
        );
    }
}
