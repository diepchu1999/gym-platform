package com.gym.messaging.application.port.out;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface ProcessedEventPort {
    boolean claim(String consumerName, UUID eventId, OffsetDateTime processedAt);
}
