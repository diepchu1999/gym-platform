package com.gym.pt.application.command;

import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record CreatePtBookingCommand(
        String memberCode,
        String branchCode,
        String trainerCode,
        String ptSessionPassCode,
        OffsetDateTime startTime,
        String keycloakUserId
) {
    public static CreatePtBookingCommand from(
            String memberCode,
            String branchCode,
            String trainerCode,
            String ptSessionPassCode,
            String startTime,
            String keycloakUserId
    ) {
        return new CreatePtBookingCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(trainerCode, "trainerCode"),
                Validations.requireText(ptSessionPassCode, "ptSessionPassCode"),
                Validations.requireDateTime(startTime, "startTime"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
