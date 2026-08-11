package com.gym.promotion.api;

import java.time.OffsetDateTime;

public interface CouponSettlement {
    void requireReservedForPayment(long orderId, long couponId, OffsetDateTime at);

    void consumeReservedForPaidOrder(long orderId, long couponId, OffsetDateTime consumedAt);

    boolean releaseReservedForCancelledOrder(long orderId, OffsetDateTime releasedAt);
}
