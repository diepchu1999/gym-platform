package com.gym.payment.application.service;

import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClassPassPaymentPreparationServiceTests {
    @Test
    void acceptsContractFreeClassPassOrderWithOneSessionItem() {
        OffsetDateTime now = OffsetDateTime.of(
                2026, 8, 6, 10, 0, 0, 0, ZoneOffset.UTC
        );
        CustomerOrder order = CustomerOrder.of(
                1L,
                "ORD-000001",
                2L,
                3L,
                OrderType.CLASS_PASS,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                new BigDecimal("500000.00"),
                "VND",
                "order-key",
                "fingerprint",
                now,
                now
        );
        CustomerOrderItem item = new CustomerOrderItem(
                4L,
                order.id(),
                OrderItemType.SESSION,
                5L,
                "10 class sessions",
                1,
                new BigDecimal("500000.00"),
                new BigDecimal("500000.00"),
                now
        );
        PackagePlanRef plan = new PackagePlanRef(
                5L,
                "PASS-10",
                "10 class sessions",
                "CLASS_PASS",
                30,
                10,
                new BigDecimal("500000.00"),
                "VND",
                false,
                false,
                true
        );
        ReadCustomerOrderPort readPort = mock(ReadCustomerOrderPort.class);
        PackagePlanDirectory plans = mock(PackagePlanDirectory.class);
        when(readPort.listItems(order.id())).thenReturn(List.of(item));
        when(plans.findRefById(plan.id())).thenReturn(Optional.of(plan));
        ClassPassPaymentPreparationService service =
                new ClassPassPaymentPreparationService(readPort, plans);

        PreparedClassPassPayment result = service.prepare(order);

        assertEquals(plan, result.packagePlan());
    }
}
