package com.gym.inventory.application.service;

import com.gym.inventory.api.InventorySaleProvisioning;
import com.gym.inventory.api.InventorySaleRef;
import com.gym.inventory.api.InventorySaleType;
import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.WriteInventoryStockPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.domain.FefoBatchAllocator;
import com.gym.inventory.domain.ProductType;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventorySaleServiceTests {
    private ReadProductPort products;
    private ReadProductBatchPort batches;
    private WriteProductBatchPort batchWriter;
    private WriteInventoryStockPort stockWriter;
    private InventorySaleService service;

    @BeforeEach
    void setUp() {
        products = mock(ReadProductPort.class);
        batches = mock(ReadProductBatchPort.class);
        batchWriter = mock(WriteProductBatchPort.class);
        stockWriter = mock(WriteInventoryStockPort.class);
        service = new InventorySaleService(
                products,
                mock(ReadInventoryStockPort.class),
                batches,
                batchWriter,
                stockWriter,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void twoSalesCompetingForLastUntrackedItemHaveExactlyOneWinner() {
        ReadProductPort.ProductSource product = product(false);
        when(products.findByIds(anyCollection())).thenReturn(List.of(product));
        when(stockWriter.recordSale(any()))
                .thenReturn(Optional.of(new WriteInventoryStockPort.SoldStock(0)))
                .thenReturn(Optional.empty());

        InventorySaleRef winner = service.activate(activation(100L, 1001L));
        DomainException loser = assertThrows(
                DomainException.class,
                () -> service.activate(activation(101L, 1002L))
        );

        assertEquals(1, winner.totalQuantity());
        assertEquals("Insufficient stock for product SKU-TEST at this branch", loser.getMessage());
        verify(stockWriter, times(2)).recordSale(any());
    }

    @Test
    void trackedSaleConsumesNearestExpiryFirstAndNullExpiryLast() {
        ReadProductPort.ProductSource product = product(true);
        when(products.findByIds(anyCollection())).thenReturn(List.of(product));
        when(batches.lockIssuableFefo(
                product.id(), 7L, LocalDate.of(2026, 8, 8)
        )).thenReturn(List.of(
                new FefoBatchAllocator.AvailableBatch(30L, "NO-EXPIRY", null, 9),
                new FefoBatchAllocator.AvailableBatch(
                        20L, "LATER", LocalDate.of(2026, 10, 1), 3
                ),
                new FefoBatchAllocator.AvailableBatch(
                        10L, "NEAREST", LocalDate.of(2026, 8, 20), 2
                )
        ));
        when(batchWriter.deductSaleBatch(any())).thenReturn(
                Optional.of(new WriteProductBatchPort.MutatedBatch(10L, 0)),
                Optional.of(new WriteProductBatchPort.MutatedBatch(20L, 1))
        );
        when(stockWriter.recordSale(any()))
                .thenReturn(Optional.of(new WriteInventoryStockPort.SoldStock(7)));

        service.activate(activation(100L, 1001L, 4));

        ArgumentCaptor<WriteProductBatchPort.SaleBatchDeduction> deductions =
                ArgumentCaptor.forClass(WriteProductBatchPort.SaleBatchDeduction.class);
        verify(batchWriter, times(2)).deductSaleBatch(deductions.capture());
        assertEquals(
                List.of("NEAREST", "LATER"),
                deductions.getAllValues().stream()
                        .map(value -> value.allocation().batchNo())
                        .toList()
        );
        assertEquals(
                List.of(2, 2),
                deductions.getAllValues().stream()
                        .map(value -> value.allocation().quantity())
                        .toList()
        );
    }

    private static InventorySaleProvisioning.Activation activation(
            long orderId,
            long orderItemId
    ) {
        return activation(orderId, orderItemId, 1);
    }

    private static InventorySaleProvisioning.Activation activation(
            long orderId,
            long orderItemId,
            int quantity
    ) {
        return new InventorySaleProvisioning.Activation(
                orderId,
                "ORD-" + orderId,
                7L,
                InventorySaleType.POS_PRODUCT,
                "VND",
                9L,
                List.of(new InventorySaleProvisioning.Line(
                        orderItemId, 1L, quantity
                ))
        );
    }

    private static ReadProductPort.ProductSource product(boolean trackBatch) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-08T03:00:00Z");
        return new ReadProductPort.ProductSource(
                1L,
                "SKU-TEST",
                "Test product",
                "TEST",
                ProductType.SUPPLEMENT,
                null,
                null,
                null,
                new BigDecimal("10000.00"),
                "VND",
                trackBatch,
                true,
                now,
                now
        );
    }
}
