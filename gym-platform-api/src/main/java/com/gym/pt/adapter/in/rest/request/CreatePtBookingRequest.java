package com.gym.pt.adapter.in.rest.request;

public record CreatePtBookingRequest(
        String memberCode,
        String branchCode,
        String trainerCode,
        String ptSessionPassCode,
        String startTime
) {
}
