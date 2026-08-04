package com.gym.messaging.application.service;

import com.gym.messaging.api.OutboxRecorder;
import com.gym.messaging.application.port.out.WriteOutboxEventPort;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;

@Service
class OutboxRecordingService implements OutboxRecorder {
    private final WriteOutboxEventPort writeOutboxEventPort;

    OutboxRecordingService(WriteOutboxEventPort writeOutboxEventPort) {
        this.writeOutboxEventPort = writeOutboxEventPort;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            String aggregateType,
            long aggregateId,
            String eventType,
            Map<String, ?> payload
    ) {
        if (aggregateId <= 0) {
            throw DomainException.validation("aggregateId must be positive");
        }
        writeOutboxEventPort.insert(new WriteOutboxEventPort.NewOutboxEvent(
                Validations.requireText(aggregateType, "aggregateType"),
                aggregateId,
                Validations.requireText(eventType, "eventType"),
                Map.copyOf(Objects.requireNonNull(payload, "payload"))
        ));
    }
}
