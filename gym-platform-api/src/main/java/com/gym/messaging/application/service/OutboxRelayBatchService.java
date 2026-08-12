package com.gym.messaging.application.service;

import com.gym.messaging.application.port.in.ProcessOutboxRelayBatchUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class OutboxRelayBatchService implements ProcessOutboxRelayBatchUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxRelayBatchService.class);

    private final OutboxEventProcessingService processingService;
    private final OutboxFailureRecordingService failureRecordingService;
    private final OutboxRelaySettings settings;

    OutboxRelayBatchService(
            OutboxEventProcessingService processingService,
            OutboxFailureRecordingService failureRecordingService,
            OutboxRelaySettings settings
    ) {
        this.processingService = processingService;
        this.failureRecordingService = failureRecordingService;
        this.settings = settings;
    }

    @Override
    public RelayBatchResult processNextBatch() {
        int claimed = 0;
        int published = 0;
        int failed = 0;
        for (int index = 0; index < settings.batchSize(); index++) {
            try {
                OutboxEventProcessingService.ProcessResult result = processingService.processNext();
                if (result == OutboxEventProcessingService.ProcessResult.NONE) {
                    break;
                }
                claimed++;
                published++;
            } catch (OutboxDispatchAttemptException failure) {
                claimed++;
                failed++;
                LOGGER.warn(
                        "Outbox dispatch failed for event {} (permanent={}): {}",
                        failure.eventId(), failure.permanent(), failure.safeReason()
                );
                failureRecordingService.record(failure);
            } catch (RuntimeException unexpected) {
                LOGGER.error("Outbox relay batch stopped by an infrastructure failure", unexpected);
                break;
            }
        }
        return new RelayBatchResult(claimed, published, failed);
    }
}
