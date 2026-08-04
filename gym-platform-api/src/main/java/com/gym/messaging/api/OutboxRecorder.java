package com.gym.messaging.api;

import java.util.Map;

public interface OutboxRecorder {
    void record(
            String aggregateType,
            long aggregateId,
            String eventType,
            Map<String, ?> payload
    );
}
