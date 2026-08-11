package com.gym.promotion.application.service;

import com.gym.promotion.application.port.in.CouponReservationAutomationUseCase;
import com.gym.promotion.application.port.out.WriteCouponPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class CouponReservationAutomationService implements CouponReservationAutomationUseCase {
    private final WriteCouponPort writePort;
    private final Clock clock;
    private final int batchSize;

    CouponReservationAutomationService(
            WriteCouponPort writePort,
            Clock clock,
            @Value("${promotion.coupon-cleanup.batch-size:100}") int batchSize
    ) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "promotion.coupon-cleanup.batch-size must be positive"
            );
        }
        this.writePort = writePort;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    @Override
    @Transactional
    public int releaseNextExpiredBatch() {
        return writePort.releaseNextExpiredBatch(OffsetDateTime.now(clock), batchSize);
    }
}
