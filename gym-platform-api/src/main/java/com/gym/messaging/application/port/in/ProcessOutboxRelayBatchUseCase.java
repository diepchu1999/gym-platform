package com.gym.messaging.application.port.in;

public interface ProcessOutboxRelayBatchUseCase {
    RelayBatchResult processNextBatch();

    record RelayBatchResult(
            int claimed,
            int published,
            int failedAttempts
    ) {
    }
}
