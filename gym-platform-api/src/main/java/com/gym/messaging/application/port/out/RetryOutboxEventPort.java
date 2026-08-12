package com.gym.messaging.application.port.out;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface RetryOutboxEventPort {
    int retryFailed(UUID eventId, OffsetDateTime nextAttemptAt);
}
