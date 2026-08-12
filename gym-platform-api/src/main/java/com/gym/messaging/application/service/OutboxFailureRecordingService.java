package com.gym.messaging.application.service;

import com.gym.messaging.application.port.out.RelayOutboxEventPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class OutboxFailureRecordingService {
    private final RelayOutboxEventPort relayPort;
    private final OutboxRelaySettings settings;
    private final Clock clock;

    OutboxFailureRecordingService(
            RelayOutboxEventPort relayPort,
            OutboxRelaySettings settings,
            Clock clock
    ) {
        this.relayPort = relayPort;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void record(OutboxDispatchAttemptException failure) {
        relayPort.recordFailure(
                failure.eventId(),
                OffsetDateTime.now(clock),
                failure.safeReason(),
                failure.permanent(),
                settings.maxAttempts(),
                settings.initialBackoffSeconds(),
                settings.maxBackoffSeconds()
        );
    }
}
