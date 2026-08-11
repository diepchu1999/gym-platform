package com.gym.payment.application.service;

import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.promotion.api.CouponSettlement;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class OrderCouponSettlementServiceTests {
    @Test
    void orderWithoutCouponIsNotAffectedByCouponSettlement() {
        CouponSettlement settlement = mock(CouponSettlement.class);
        OrderCouponSettlementService service = new OrderCouponSettlementService(settlement);
        OffsetDateTime now = OffsetDateTime.parse("2026-08-10T10:00:00Z");
        CustomerOrder order = CustomerOrder.of(
                1L, "ORD-000001", 2L, 3L, OrderType.PACKAGE,
                4L, null, OrderStatus.PENDING_PAYMENT,
                new BigDecimal("1000000.00"), "VND", "idem", "fingerprint", now, now
        );

        service.requirePayableIfPresent(order, now);
        service.consumeIfPresent(order, now);

        verifyNoInteractions(settlement);
    }
}
