package com.gym.privateroom.application.port.in;

import java.time.OffsetDateTime;

public interface PrivateRoomQuotaAutomationUseCase {
    int releaseExpiredForQuota(long quotaId, OffsetDateTime releasedAt);

    int releaseNextExpiredBatch();
}
