package com.gym.massage.application.command;

import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record CreateMassageBookingCommand(
        String memberCode,
        String branchCode,
        String serviceCode,
        String roomCode,
        String massageStaffEmployeeCode,
        OffsetDateTime startTime,
        String keycloakUserId
) {
    public static CreateMassageBookingCommand from(
            String memberCode,
            String branchCode,
            String serviceCode,
            String roomCode,
            String massageStaffEmployeeCode,
            String startTime,
            String keycloakUserId
    ) {
        return new CreateMassageBookingCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(serviceCode, "serviceCode"),
                Validations.requireText(roomCode, "roomCode"),
                Validations.requireText(
                        massageStaffEmployeeCode,
                        "massageStaffEmployeeCode"
                ),
                Validations.requireDateTime(startTime, "startTime"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
