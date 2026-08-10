package com.gym.payment.application.service;

import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.pt.api.PtPackagePlanTierDirectory;
import com.gym.pt.api.PtPackagePlanTierRef;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PtSessionPaymentPreparationServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T03:00:00Z");
    private static final PackagePlanRef PLAN = new PackagePlanRef(
            5L,
            "PT-10",
            "10 PT sessions",
            "PT_SESSION",
            30,
            10,
            new BigDecimal("3000000.00"),
            "VND",
            false,
            false,
            true
    );
    private static final CustomerOrder ORDER = CustomerOrder.of(
            1L,
            "ORD-000001",
            2L,
            3L,
            OrderType.PT_SESSION,
            null,
            null,
            OrderStatus.PENDING_PAYMENT,
            PLAN.price(),
            PLAN.currency(),
            "order-key",
            "fingerprint",
            NOW,
            NOW
    );

    private PtPackagePlanTierDirectory tierDirectory;
    private PtSessionPaymentPreparationService service;

    @BeforeEach
    void setUp() {
        ReadCustomerOrderPort readPort = mock(ReadCustomerOrderPort.class);
        PackagePlanDirectory plans = mock(PackagePlanDirectory.class);
        tierDirectory = mock(PtPackagePlanTierDirectory.class);
        service = new PtSessionPaymentPreparationService(readPort, plans, tierDirectory);
        when(readPort.listItems(ORDER.id())).thenReturn(List.of(new CustomerOrderItem(
                4L,
                ORDER.id(),
                OrderItemType.SESSION,
                PLAN.id(),
                PLAN.name(),
                1,
                PLAN.price(),
                PLAN.price(),
                NOW
        )));
        when(plans.findRefById(PLAN.id())).thenReturn(Optional.of(PLAN));
    }

    @Test
    void acceptsMappedPtSessionPlan() {
        when(tierDirectory.findByPackagePlanId(PLAN.id())).thenReturn(Optional.of(
                new PtPackagePlanTierRef(PLAN.id(), 6L, "PTT-000001", "Standard")
        ));

        PreparedPtSessionPayment result = service.prepare(ORDER);

        assertEquals(PLAN, result.packagePlan());
    }

    @Test
    void rejectsActivationPreparationWhenMappingWasRemoved() {
        when(tierDirectory.findByPackagePlanId(PLAN.id())).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.prepare(ORDER)
        );

        assertEquals(
                "PT package plan tier mapping is missing during payment activation",
                exception.getMessage()
        );
    }
}
