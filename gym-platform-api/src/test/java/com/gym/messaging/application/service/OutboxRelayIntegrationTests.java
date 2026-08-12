package com.gym.messaging.application.service;

import com.gym.messaging.application.dispatch.OutboxEventConsumer;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import com.gym.messaging.application.port.in.ProcessOutboxRelayBatchUseCase;
import com.gym.messaging.application.port.out.RelayOutboxEventPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "kyc.identity-pepper=context-load-test-secret",
        "messaging.outbox.relay-enabled=false",
        "messaging.outbox.batch-size=10"
})
@Import(OutboxRelayIntegrationTests.ConsumerConfiguration.class)
class OutboxRelayIntegrationTests {
    private static final String EVENT_PREFIX = "P9Integration";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ProcessOutboxRelayBatchUseCase relay;

    @Autowired
    private RelayOutboxEventPort relayPort;

    @Autowired
    private RecordingTestConsumer consumer;

    @BeforeEach
    void resetConsumer() {
        consumer.reset();
    }

    @AfterEach
    void deleteTestEvents() {
        jdbc.update(
                "DELETE FROM messaging.processed_event WHERE event_id IN "
                        + "(SELECT event_id FROM messaging.outbox_event WHERE event_type LIKE ?)",
                EVENT_PREFIX + "%"
        );
        jdbc.update(
                "DELETE FROM messaging.outbox_event WHERE event_type LIKE ?",
                EVENT_PREFIX + "%"
        );
    }

    @Test
    void twoRelayInstancesDoNotProcessOneEventTwice() throws Exception {
        UUID eventId = insertEvent(
                EVENT_PREFIX + "Success",
                aggregateKey("parallel"),
                1L,
                OffsetDateTime.parse("2000-01-01T00:00:00Z")
        );
        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            List<Future<?>> futures = List.of(
                    executor.submit(() -> runRelayAfter(start)),
                    executor.submit(() -> runRelayAfter(start))
            );
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        }

        assertEquals(1, consumer.handledCount(eventId));
        assertEquals(1, processedCount(eventId));
        assertEquals("PUBLISHED", status(eventId));
    }

    @Test
    void failedEventBlocksOnlyLaterEventsOfItsOwnAggregate() {
        String blockedAggregate = aggregateKey("blocked");
        String independentAggregate = aggregateKey("independent");
        UUID failed = insertEvent(
                EVENT_PREFIX + "PermanentFailure",
                blockedAggregate,
                10L,
                OffsetDateTime.parse("2001-01-01T00:00:00Z")
        );
        UUID blocked = insertEvent(
                EVENT_PREFIX + "Success",
                blockedAggregate,
                10L,
                OffsetDateTime.parse("2001-01-01T00:00:01Z")
        );
        UUID independent = insertEvent(
                EVENT_PREFIX + "Success",
                independentAggregate,
                20L,
                OffsetDateTime.parse("2001-01-01T00:00:02Z")
        );

        ProcessOutboxRelayBatchUseCase.RelayBatchResult result = relay.processNextBatch();

        assertEquals(2, result.claimed());
        assertEquals(1, result.published());
        assertEquals(1, result.failedAttempts());
        assertEquals("FAILED", status(failed));
        assertEquals("PENDING", status(blocked));
        assertEquals("PUBLISHED", status(independent));
        assertEquals(0, consumer.handledCount(blocked));
        assertEquals(1, consumer.handledCount(independent));
    }

    @Test
    void eventWithoutConsumerIsClosedAsPublished() {
        UUID eventId = insertEvent(
                EVENT_PREFIX + "NoConsumer",
                aggregateKey("unknown"),
                30L,
                OffsetDateTime.parse("1998-01-01T00:00:00Z")
        );

        relay.processNextBatch();

        assertEquals("PUBLISHED", status(eventId));
        assertEquals(0, processedCount(eventId));
    }

    @Test
    void unsupportedEventVersionIsPermanentFailure() {
        UUID eventId = insertEvent(
                EVENT_PREFIX + "Success",
                aggregateKey("version"),
                40L,
                OffsetDateTime.parse("1997-01-01T00:00:00Z"),
                "{\"eventVersion\":2}"
        );

        relay.processNextBatch();

        assertEquals("FAILED", status(eventId));
        assertEquals(0, processedCount(eventId));
    }

    @Test
    void transientFailureBecomesDeadLetterOnFifthAttempt() {
        OffsetDateTime attemptedAt = OffsetDateTime.parse("2026-08-11T03:00:00Z");
        UUID eventId = insertEvent(
                EVENT_PREFIX + "NoConsumer",
                aggregateKey("retry"),
                50L,
                attemptedAt
        );

        for (int attempt = 1; attempt <= 5; attempt++) {
            RelayOutboxEventPort.FailureResult result = relayPort.recordFailure(
                    eventId,
                    attemptedAt.plusSeconds(attempt),
                    "Transient test failure",
                    false,
                    5,
                    1,
                    8
            ).orElseThrow();
            assertEquals(attempt, result.retryCount());
            assertEquals(attempt == 5 ? "FAILED" : "PENDING", result.status());
        }
    }

    private void runRelayAfter(CountDownLatch start) {
        try {
            start.await();
            relay.processNextBatch();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private UUID insertEvent(
            String eventType,
            String aggregateType,
            long aggregateId,
            OffsetDateTime occurredAt
    ) {
        return insertEvent(
                eventType, aggregateType, aggregateId, occurredAt,
                "{\"eventVersion\":1}"
        );
    }

    private UUID insertEvent(
            String eventType,
            String aggregateType,
            long aggregateId,
            OffsetDateTime occurredAt,
            String payload
    ) {
        return jdbc.queryForObject(
                """
                INSERT INTO messaging.outbox_event(
                    aggregate_type, aggregate_id, event_type, payload, occurred_at,
                    next_attempt_at
                ) VALUES (?, ?, ?, ?::jsonb, ?, ?)
                RETURNING event_id
                """,
                UUID.class,
                aggregateType,
                aggregateId,
                eventType,
                payload,
                occurredAt,
                occurredAt
        );
    }

    private static String aggregateKey(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private int processedCount(UUID eventId) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM messaging.processed_event WHERE event_id = ?",
                Integer.class,
                eventId
        );
    }

    private String status(UUID eventId) {
        return jdbc.queryForObject(
                "SELECT status FROM messaging.outbox_event WHERE event_id = ?",
                String.class,
                eventId
        );
    }

    @TestConfiguration
    static class ConsumerConfiguration {
        @Bean
        RecordingTestConsumer recordingTestConsumer() {
            return new RecordingTestConsumer();
        }
    }

    static final class RecordingTestConsumer implements OutboxEventConsumer {
        private final ConcurrentHashMap<UUID, AtomicInteger> handled = new ConcurrentHashMap<>();

        @Override
        public String consumerName() {
            return "test.p9-relay.v1";
        }

        @Override
        public boolean supports(OutboxEventEnvelope event) {
            return event.eventType().equals(EVENT_PREFIX + "Success")
                    || event.eventType().equals(EVENT_PREFIX + "PermanentFailure");
        }

        @Override
        public void handle(OutboxEventEnvelope event) {
            if (event.eventType().endsWith("PermanentFailure")) {
                throw new PermanentOutboxDispatchException("Permanent integration-test failure");
            }
            handled.computeIfAbsent(event.eventId(), ignored -> new AtomicInteger())
                    .incrementAndGet();
        }

        int handledCount(UUID eventId) {
            AtomicInteger count = handled.get(eventId);
            return count == null ? 0 : count.get();
        }

        void reset() {
            handled.clear();
        }
    }
}
