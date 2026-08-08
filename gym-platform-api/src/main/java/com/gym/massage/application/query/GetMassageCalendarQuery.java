package com.gym.massage.application.query;

import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record GetMassageCalendarQuery(
        String resourceCode,
        String branchCode,
        OffsetDateTime fromTime,
        OffsetDateTime toTime,
        String keycloakUserId
) {
    public static GetMassageCalendarQuery from(
            String resourceCode,
            String branchCode,
            String fromTime,
            String toTime,
            String keycloakUserId
    ) {
        OffsetDateTime from = Validations.requireDateTime(fromTime, "fromTime");
        OffsetDateTime to = Validations.requireDateTime(toTime, "toTime");
        if (!to.isAfter(from)) {
            throw DomainException.validation("toTime must be after fromTime");
        }
        return new GetMassageCalendarQuery(
                Validations.requireText(resourceCode, "resourceCode"),
                branchCode == null ? null : Validations.requireText(branchCode, "branchCode"),
                from,
                to,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
