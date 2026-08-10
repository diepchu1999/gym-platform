package com.gym.groupclass.application.command;

import com.gym.groupclass.domain.ClassAttendanceAction;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record MarkClassAttendanceCommand(
        String bookingCode,
        ClassAttendanceAction action,
        String keycloakUserId
) {
    public static MarkClassAttendanceCommand from(
            String bookingCode,
            String action,
            String keycloakUserId
    ) {
        return new MarkClassAttendanceCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Enums.requireStrict(ClassAttendanceAction.class, "action", action),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
