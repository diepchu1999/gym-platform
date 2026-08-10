package com.gym.privateroom.application.command;

import com.gym.privateroom.domain.PrivateRoomBookingPeriod;
import com.gym.shared.validation.Validations;

public record CreatePrivateRoomBookingCommand(
        String memberCode,
        String branchCode,
        String privateRoomCode,
        PrivateRoomBookingPeriod period,
        String keycloakUserId
) {
    public static CreatePrivateRoomBookingCommand from(
            String memberCode,
            String branchCode,
            String privateRoomCode,
            String startTime,
            String endTime,
            String keycloakUserId
    ) {
        return new CreatePrivateRoomBookingCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(privateRoomCode, "privateRoomCode"),
                PrivateRoomBookingPeriod.of(
                        Validations.requireDateTime(startTime, "startTime"),
                        Validations.requireDateTime(endTime, "endTime")
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
