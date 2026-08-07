package com.gym.privateroom.adapter.in.scheduler;

import com.gym.privateroom.application.port.in.PrivateRoomQuotaAutomationUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class PrivateRoomQuotaScheduler {
    private final PrivateRoomQuotaAutomationUseCase automation;

    PrivateRoomQuotaScheduler(PrivateRoomQuotaAutomationUseCase automation) {
        this.automation = automation;
    }

    @Scheduled(
            fixedDelayString = "${private-room.quota-cleanup.scheduler-delay-ms:30000}",
            initialDelayString = "${private-room.quota-cleanup.scheduler-initial-delay-ms:30000}"
    )
    void releaseExpiredReservations() {
        automation.releaseNextExpiredBatch();
    }
}
