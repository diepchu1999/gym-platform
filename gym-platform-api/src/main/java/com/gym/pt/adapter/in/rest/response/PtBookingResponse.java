package com.gym.pt.adapter.in.rest.response;

import com.gym.pt.application.view.PtBookingDetail;

import java.time.OffsetDateTime;

public record PtBookingResponse(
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
    public static PtBookingResponse fromDomain(PtBookingDetail detail) {
        return new PtBookingResponse(
                detail.bookingCode(),
                detail.status(),
                detail.memberCode(),
                detail.branchCode(),
                detail.trainerCode(),
                detail.trainerTierCode(),
                detail.ptSessionPassCode(),
                detail.startTime(),
                detail.endTime(),
                detail.completedByTrainerAt(),
                detail.entitlementRestoredAt()
        );
    }
}
