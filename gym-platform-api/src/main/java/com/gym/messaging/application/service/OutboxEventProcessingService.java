package com.gym.messaging.application.service;

import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import com.gym.messaging.application.port.in.DispatchOutboxEventUseCase;
import com.gym.messaging.application.port.out.RelayOutboxEventPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class OutboxEventProcessingService {
    private final RelayOutboxEventPort relayPort;
    private final DispatchOutboxEventUseCase dispatcher;
    private final Clock clock;

    OutboxEventProcessingService(
            RelayOutboxEventPort relayPort,
            DispatchOutboxEventUseCase dispatcher,
            Clock clock
    ) {
        this.relayPort = relayPort;
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    ProcessResult processNext() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        return relayPort.claimNext(now)
                .map(event -> process(event, now))
                .orElse(ProcessResult.NONE);
    }

    private ProcessResult process(
            RelayOutboxEventPort.OutboxEventSource source,
            OffsetDateTime processedAt
    ) {
        try {
            OutboxEventEnvelope event = toEnvelope(source);
            dispatcher.dispatch(event);
            if (relayPort.markPublished(source.eventId(), processedAt) != 1) {
                throw new IllegalStateException(
                        "Outbox event status changed while dispatching: " + source.eventId()
                );
            }
            return ProcessResult.PUBLISHED;
        } catch (PermanentOutboxDispatchException exception) {
            throw new OutboxDispatchAttemptException(
                    source.eventId(), true, safePermanentReason(exception), exception
            );
        } catch (RuntimeException exception) {
            throw new OutboxDispatchAttemptException(
                    source.eventId(), false,
                    "Transient outbox dispatch failure (" + exception.getClass().getSimpleName() + ")",
                    exception
            );
        }
    }

    private static OutboxEventEnvelope toEnvelope(
            RelayOutboxEventPort.OutboxEventSource source
    ) {
        JsonNode payload = source.payload();
        if (payload == null || !payload.isObject()) {
            throw new PermanentOutboxDispatchException("Outbox payload must be a JSON object");
        }
        JsonNode versionNode = payload.get("eventVersion");
        if (versionNode == null || !versionNode.isIntegralNumber()) {
            throw new PermanentOutboxDispatchException(
                    "Outbox payload requires an integer eventVersion"
            );
        }
        int version = versionNode.intValue();
        if (version != 1) {
            throw new PermanentOutboxDispatchException(
                    "Unsupported outbox eventVersion: " + version
            );
        }
        return new OutboxEventEnvelope(
                source.eventId(), source.aggregateType(), source.aggregateId(),
                source.eventType(), version, payload, source.occurredAt()
        );
    }

    private static String safePermanentReason(PermanentOutboxDispatchException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "Permanent outbox dispatch failure";
        }
        return message.length() <= 500 ? message : message.substring(0, 500);
    }

    enum ProcessResult {
        NONE,
        PUBLISHED
    }
}
