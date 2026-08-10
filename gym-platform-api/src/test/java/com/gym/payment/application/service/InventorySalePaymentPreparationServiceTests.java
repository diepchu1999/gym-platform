package com.gym.payment.application.service;

import com.gym.inventory.api.InventorySaleDirectory;
import com.gym.inventory.api.InventorySaleType;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventorySalePaymentPreparationServiceTests {
    private static final OffsetDateTime NOW =
            OffsetDateTime.parse("2026-08-08T03:00:00Z");
    private static final BigDecimal UNIT_PRICE = new BigDecimal("15000.00");
    private static final CustomerOrder POS_ORDER = order(OrderType.POS_PRODUCT);

    private ReadCustomerOrderPort orders;
    private InventorySaleDirectory inventorySales;
    private InventorySalePaymentPreparationService service;

    @BeforeEach
    void setUp() {
        orders = mock(ReadCustomerOrderPort.class);
        inventorySales = mock(InventorySaleDirectory.class);
        service = new InventorySalePaymentPreparationService(orders, inventorySales);
    }

    @Test
    void validatesServerSnapshotAndPreparesCounterSale() {
        CustomerOrderItem item = item(OrderItemType.PRODUCT);
        when(orders.listItems(POS_ORDER.id())).thenReturn(List.of(item));

        PreparedInventorySalePayment prepared = service.prepare(POS_ORDER, 99L);

        assertEquals(InventorySaleType.POS_PRODUCT, prepared.saleType());
        assertEquals(99L, prepared.soldByStaffId());
        assertEquals(1L, prepared.lines().getFirst().productId());
        verify(inventorySales).validateSnapshot(
                eq(POS_ORDER.branchId()),
                eq(InventorySaleType.POS_PRODUCT),
                eq("VND"),
                eq(List.of(new InventorySaleDirectory.SnapshotItem(
                        1L,
                        2,
                        UNIT_PRICE,
                        new BigDecimal("30000.00")
                )))
        );
    }

    @Test
    void rejectsOrderItemTypeThatDoesNotMatchSaleType() {
        when(orders.listItems(POS_ORDER.id())).thenReturn(List.of(
                item(OrderItemType.PANTRY)
        ));

        assertThrows(DomainException.class, () -> service.prepare(POS_ORDER, 99L));
    }

    private static CustomerOrder order(OrderType orderType) {
        return CustomerOrder.of(
                10L,
                "ORD-000010",
                3L,
                7L,
                orderType,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                new BigDecimal("30000.00"),
                "VND",
                "order-key",
                "fingerprint",
                NOW,
                NOW
        );
    }

    private static CustomerOrderItem item(OrderItemType itemType) {
        return new CustomerOrderItem(
                20L,
                POS_ORDER.id(),
                itemType,
                1L,
                "Test product (SKU-TEST)",
                2,
                UNIT_PRICE,
                new BigDecimal("30000.00"),
                NOW
        );
    }
}
