package com.gym.privateroom.application.service;

import com.gym.privateroom.application.port.in.PrivateRoomQuotaAutomationUseCase;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.shared.error.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class PrivateRoomQuotaAutomationService implements PrivateRoomQuotaAutomationUseCase {
    private final WritePrivateRoomPort writePort;
    private final Clock clock;
    private final int batchSize;

    PrivateRoomQuotaAutomationService(
            WritePrivateRoomPort writePort,
            Clock clock,
            @Value("${private-room.quota-cleanup.batch-size:100}") int batchSize
    ) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "private-room.quota-cleanup.batch-size must be positive"
            );
        }
        this.writePort = writePort;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int releaseExpiredForQuota(long quotaId, OffsetDateTime releasedAt) {
        if (quotaId <= 0 || releasedAt == null) {
            throw DomainException.validation("quotaId and releasedAt are required");
        }
        return requireConsistent(writePort.releaseExpiredReservationsForQuota(
                quotaId,
                releasedAt
        ));
    }

    @Override
    @Transactional
    public int releaseNextExpiredBatch() {
        return requireConsistent(writePort.releaseNextExpiredReservationBatch(
                OffsetDateTime.now(clock),
                batchSize
        ));
    }

    private static int requireConsistent(WritePrivateRoomPort.QuotaCleanupResult result) {
        if (!result.consistent()) {
            throw DomainException.conflict(
                    "Private-room quota reservation counter is inconsistent with its ledger"
            );
        }
        return result.releasedReservations();
    }
}
