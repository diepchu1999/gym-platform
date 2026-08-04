package com.gym.messaging.application.port.out;

import java.util.Map;

public interface WriteOutboxEventPort {
    void insert(NewOutboxEvent event);

    record NewOutboxEvent(
            String aggregateType,
            long aggregateId,
            String eventType,
            Map<String, ?> payload
    ) {
    }
}
