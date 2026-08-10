package com.gym.payment.application.service;

import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class OrderPaymentPreparationServiceTests {
    @Test
    void rejectsOnlinePreparationForInventorySaleOrders() {
        OrderPaymentPreparationService service = new OrderPaymentPreparationService(
                mock(PackagePaymentPreparationService.class),
                mock(ClassPassPaymentPreparationService.class),
                mock(PtSessionPaymentPreparationService.class),
                mock(PrivateRoomPaymentPreparationService.class),
                mock(MassagePaymentPreparationService.class),
                mock(InventorySalePaymentPreparationService.class)
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.prepare(order(OrderType.POS_PRODUCT))
        );

        assertEquals(
                "POS and pantry orders support counter payment only",
                exception.getMessage()
        );
    }

    private static CustomerOrder order(OrderType type) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-08T03:00:00Z");
        return CustomerOrder.of(
                10L,
                "ORD-000010",
                3L,
                7L,
                type,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                new BigDecimal("30000.00"),
                "VND",
                "order-key",
                "fingerprint",
                now,
                now
        );
    }
}
