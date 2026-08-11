package com.gym.messaging.application.service;

import java.util.UUID;

final class OutboxDispatchAttemptException extends RuntimeException {
    private final UUID eventId;
    private final boolean permanent;
    private final String safeReason;

    OutboxDispatchAttemptException(
            UUID eventId,
            boolean permanent,
            String safeReason,
            Throwable cause
    ) {
        super(safeReason, cause);
        this.eventId = eventId;
        this.permanent = permanent;
        this.safeReason = safeReason;
    }

    UUID eventId() {
        return eventId;
    }

    boolean permanent() {
        return permanent;
    }

    String safeReason() {
        return safeReason;
    }
}
