package com.gym.promotion.api;

public interface CouponApplication {
    CouponPriceSnapshot reserveForOrder(CouponApplicationRequest request);
}
