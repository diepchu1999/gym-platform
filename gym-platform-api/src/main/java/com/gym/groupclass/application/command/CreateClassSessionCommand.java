package com.gym.groupclass.application.command;

import com.gym.groupclass.domain.ClassSessionPeriod;
import com.gym.shared.validation.Validations;

public record CreateClassSessionCommand(
        String classTypeCode,
        String branchCode,
        String roomCode,
        String instructorEmployeeCode,
        ClassSessionPeriod period,
        int capacity,
        String keycloakUserId
) {
    public static CreateClassSessionCommand from(
            String classTypeCode,
            String branchCode,
            String roomCode,
            String instructorEmployeeCode,
            String startTime,
            String endTime,
            Integer capacity,
            String keycloakUserId
    ) {
        return new CreateClassSessionCommand(
                Validations.requireText(classTypeCode, "classTypeCode"),
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(roomCode, "roomCode"),
                Validations.requireText(instructorEmployeeCode, "instructorEmployeeCode"),
                new ClassSessionPeriod(
                        Validations.requireDateTime(startTime, "startTime"),
                        Validations.requireDateTime(endTime, "endTime")
                ),
                Validations.requirePositive(capacity, "capacity"),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
