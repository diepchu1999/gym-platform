package com.gym.messaging.application.service;

import com.gym.messaging.application.dispatch.OutboxEventConsumer;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.port.out.ProcessedEventPort;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OutboxEventDispatcherTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-08-11T03:00:00Z"), ZoneOffset.UTC
    );

    @Test
    void dispatchingTheSameEventTwiceRunsEachConsumerSideEffectOnce() throws Exception {
        UUID eventId = UUID.randomUUID();
        AtomicInteger sideEffects = new AtomicInteger();
        InMemoryProcessedEvents processedEvents = new InMemoryProcessedEvents();
        OutboxEventConsumer consumer = new OutboxEventConsumer() {
            @Override
            public String consumerName() {
                return "test.membership-activated.v1";
            }

            @Override
            public boolean supports(OutboxEventEnvelope event) {
                return true;
            }

            @Override
            public void handle(OutboxEventEnvelope event) {
                sideEffects.incrementAndGet();
            }
        };
        OutboxEventDispatcher dispatcher = new OutboxEventDispatcher(
                java.util.List.of(consumer), processedEvents, CLOCK
        );
        OutboxEventEnvelope envelope = new OutboxEventEnvelope(
                eventId, "membership", 1L, "MembershipActivated", 1,
                new ObjectMapper().readTree("{\"eventVersion\":1}"),
                OffsetDateTime.now(CLOCK)
        );

        dispatcher.dispatch(envelope);
        dispatcher.dispatch(envelope);

        assertEquals(1, sideEffects.get());
        assertEquals(1, processedEvents.claimed.size());
    }

    private static final class InMemoryProcessedEvents implements ProcessedEventPort {
        private final Set<String> claimed = new HashSet<>();

        @Override
        public boolean claim(String consumerName, UUID eventId, OffsetDateTime processedAt) {
            return claimed.add(consumerName + ":" + eventId);
        }
    }
}
