package com.gym.promotion.adapter.in.scheduler;

import com.gym.promotion.application.port.in.CouponReservationAutomationUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class CouponReservationScheduler {
    private final CouponReservationAutomationUseCase automation;

    CouponReservationScheduler(CouponReservationAutomationUseCase automation) {
        this.automation = automation;
    }

    @Scheduled(
            fixedDelayString = "${promotion.coupon-cleanup.scheduler-delay-ms:30000}",
            initialDelayString = "${promotion.coupon-cleanup.scheduler-initial-delay-ms:30000}"
    )
    void releaseExpiredReservations() {
        automation.releaseNextExpiredBatch();
    }
}
