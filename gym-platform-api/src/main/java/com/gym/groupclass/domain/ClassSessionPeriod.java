package com.gym.groupclass.domain;

import com.gym.shared.error.DomainException;

import java.time.OffsetDateTime;
import java.util.Objects;

public record ClassSessionPeriod(OffsetDateTime startTime, OffsetDateTime endTime) {
    public ClassSessionPeriod {
        Objects.requireNonNull(startTime, "startTime");
        Objects.requireNonNull(endTime, "endTime");
        if (!endTime.isAfter(startTime)) {
            throw DomainException.validation("endTime must be after startTime");
        }
    }
}
