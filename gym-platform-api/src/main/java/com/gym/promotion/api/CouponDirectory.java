package com.gym.promotion.api;

import java.util.Optional;

public interface CouponDirectory {
    Optional<CouponRef> findById(long couponId);
}
