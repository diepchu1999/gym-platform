package com.gym.booking.api;

import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.List;

public interface BookingInterruptionRecovery {
    Optional<BookingInterruptionRecoveryRef> findByCode(String interruptionCode);

    List<BookingInterruptionRecoveryRef> findByGroupIncidentCode(String incidentCode);

    PageResponse<GroupInterruptionRecoverySummaryRef> findGroupPage(
            long branchId,
            String approvalStatus,
            int page,
            int size
    );

    PageResponse<BookingInterruptionRecoveryRef> findPage(
            long branchId,
            String approvalStatus,
            int page,
            int size
    );

    ReviewResult approve(
            String interruptionCode,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt
    );

    ReviewResult reject(
            String interruptionCode,
            long reviewerStaffId,
            String reason,
            OffsetDateTime reviewedAt
    );

    record ReviewResult(BookingInterruptionRecoveryRef interruption, boolean claimed) {
    }
}
