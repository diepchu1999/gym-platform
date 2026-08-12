package com.gym.messaging.adapter.in.scheduler;

import com.gym.messaging.application.port.in.ProcessOutboxRelayBatchUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "messaging.outbox.relay-enabled",
        havingValue = "true"
)
class OutboxRelayScheduler {
    private final ProcessOutboxRelayBatchUseCase relay;

    OutboxRelayScheduler(ProcessOutboxRelayBatchUseCase relay) {
        this.relay = relay;
    }

    @Scheduled(
            fixedDelayString = "${messaging.outbox.scheduler-delay-ms:5000}",
            initialDelayString = "${messaging.outbox.scheduler-initial-delay-ms:30000}"
    )
    void dispatchPendingEvents() {
        relay.processNextBatch();
    }
}
