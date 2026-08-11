package com.gym.messaging.application.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
class OutboxRelaySettings {
    private final int batchSize;
    private final int maxAttempts;
    private final Duration initialBackoff;
    private final Duration maxBackoff;

    OutboxRelaySettings(
            @Value("${messaging.outbox.batch-size:100}") int batchSize,
            @Value("${messaging.outbox.max-attempts:5}") int maxAttempts,
            @Value("${messaging.outbox.initial-backoff:PT5S}") Duration initialBackoff,
            @Value("${messaging.outbox.max-backoff:PT5M}") Duration maxBackoff
    ) {
        if (batchSize < 1 || batchSize > 1_000) {
            throw new IllegalArgumentException("messaging.outbox.batch-size must be between 1 and 1000");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("messaging.outbox.max-attempts must be positive");
        }
        if (initialBackoff.isNegative() || initialBackoff.isZero()) {
            throw new IllegalArgumentException("messaging.outbox.initial-backoff must be positive");
        }
        if (maxBackoff.compareTo(initialBackoff) < 0) {
            throw new IllegalArgumentException(
                    "messaging.outbox.max-backoff must not be shorter than initial-backoff"
            );
        }
        this.batchSize = batchSize;
        this.maxAttempts = maxAttempts;
        this.initialBackoff = initialBackoff;
        this.maxBackoff = maxBackoff;
    }

    int batchSize() {
        return batchSize;
    }

    int maxAttempts() {
        return maxAttempts;
    }

    long initialBackoffSeconds() {
        return initialBackoff.toSeconds();
    }

    long maxBackoffSeconds() {
        return maxBackoff.toSeconds();
    }
}
