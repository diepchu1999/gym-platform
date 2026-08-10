package com.gym.privateroom.application.query;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record GetPrivateRoomCalendarQuery(
        String privateRoomCode,
        OffsetDateTime fromTime,
        OffsetDateTime toTime,
        String keycloakUserId
) {
    public static GetPrivateRoomCalendarQuery from(
            String privateRoomCode,
            String fromTime,
            String toTime,
            String keycloakUserId
    ) {
        OffsetDateTime from = Validations.requireDateTime(fromTime, "fromTime");
        OffsetDateTime to = Validations.requireDateTime(toTime, "toTime");
        if (!to.isAfter(from)) {
            throw DomainException.validation("toTime must be after fromTime");
        }
        return new GetPrivateRoomCalendarQuery(
                Validations.requireText(privateRoomCode, "privateRoomCode"),
                from,
                to,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
