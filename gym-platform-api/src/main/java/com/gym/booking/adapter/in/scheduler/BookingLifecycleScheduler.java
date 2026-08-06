package com.gym.booking.adapter.in.scheduler;

import com.gym.booking.application.port.in.BookingLifecycleAutomationUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class BookingLifecycleScheduler {
    private final BookingLifecycleAutomationUseCase automation;

    BookingLifecycleScheduler(BookingLifecycleAutomationUseCase automation) {
        this.automation = automation;
    }

    @Scheduled(
            fixedDelayString = "${booking.lifecycle.scheduler-delay-ms:30000}",
            initialDelayString = "${booking.lifecycle.scheduler-initial-delay-ms:30000}"
    )
    void expireUnpaidHolds() {
        automation.expireNextHoldBatch();
    }

    @Scheduled(
            fixedDelayString = "${booking.lifecycle.scheduler-delay-ms:30000}",
            initialDelayString = "${booking.lifecycle.scheduler-initial-delay-ms:30000}"
    )
    void markNoShows() {
        automation.markNextNoShowBatch();
    }
}
