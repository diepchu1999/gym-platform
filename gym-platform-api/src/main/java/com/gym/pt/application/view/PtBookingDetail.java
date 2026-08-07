package com.gym.pt.application.view;

import java.time.OffsetDateTime;

public record PtBookingDetail(
        String bookingCode,
        String status,
        String memberCode,
        String branchCode,
        String trainerCode,
        String trainerTierCode,
        String ptSessionPassCode,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        OffsetDateTime completedByTrainerAt,
        OffsetDateTime entitlementRestoredAt
) {
}
