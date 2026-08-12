package com.gym.messaging.application.service;

import com.gym.messaging.application.dispatch.OutboxEventConsumer;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.port.in.DispatchOutboxEventUseCase;
import com.gym.messaging.application.port.out.ProcessedEventPort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
class OutboxEventDispatcher implements DispatchOutboxEventUseCase {
    private final List<OutboxEventConsumer> consumers;
    private final ProcessedEventPort processedEventPort;
    private final Clock clock;

    OutboxEventDispatcher(
            List<OutboxEventConsumer> consumers,
            ProcessedEventPort processedEventPort,
            Clock clock
    ) {
        requireUniqueConsumerNames(consumers);
        this.consumers = List.copyOf(consumers);
        this.processedEventPort = processedEventPort;
        this.clock = clock;
    }

    @Override
    public void dispatch(OutboxEventEnvelope event) {
        for (OutboxEventConsumer consumer : consumers) {
            if (!consumer.supports(event)) {
                continue;
            }
            if (processedEventPort.claim(
                    consumer.consumerName(),
                    event.eventId(),
                    OffsetDateTime.now(clock)
            )) {
                consumer.handle(event);
            }
        }
    }

    private static void requireUniqueConsumerNames(List<OutboxEventConsumer> consumers) {
        Set<String> names = new HashSet<>();
        for (OutboxEventConsumer consumer : consumers) {
            String name = consumer.consumerName();
            if (name == null || name.isBlank()) {
                throw new IllegalStateException("Outbox consumer name is required");
            }
            if (!names.add(name)) {
                throw new IllegalStateException("Duplicate outbox consumer name: " + name);
            }
        }
    }
}
