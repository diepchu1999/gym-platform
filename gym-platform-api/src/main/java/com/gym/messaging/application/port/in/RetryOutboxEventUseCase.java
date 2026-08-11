package com.gym.messaging.application.port.in;

import com.gym.messaging.application.view.OutboxEventDetail;

import java.util.UUID;

public interface RetryOutboxEventUseCase {
    OutboxEventDetail retry(UUID eventId, String keycloakUserId);
}
