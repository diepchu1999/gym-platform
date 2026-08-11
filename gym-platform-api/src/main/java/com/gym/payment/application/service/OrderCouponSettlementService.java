package com.gym.payment.application.service;

import com.gym.payment.domain.CustomerOrder;
import com.gym.promotion.api.CouponSettlement;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
class OrderCouponSettlementService {
    private final CouponSettlement couponSettlement;

    OrderCouponSettlementService(CouponSettlement couponSettlement) {
        this.couponSettlement = couponSettlement;
    }

    void requirePayableIfPresent(CustomerOrder order, OffsetDateTime at) {
        if (order.couponId() != null) {
            couponSettlement.requireReservedForPayment(order.id(), order.couponId(), at);
        }
    }

    void consumeIfPresent(CustomerOrder order, OffsetDateTime consumedAt) {
        if (order.couponId() != null) {
            couponSettlement.consumeReservedForPaidOrder(
                    order.id(), order.couponId(), consumedAt
            );
        }
    }
}
