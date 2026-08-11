package com.gym.inventory.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.command.CreateStockAdjustmentCommand;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadStockAdjustmentPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WriteStockAdjustmentPort;
import com.gym.inventory.domain.ProductType;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StockAdjustmentCommandServiceTests {
    @Test
    void expiredBatchCanStillBeWrittenOffByAdjustment() {
        ReadProductPort products = mock(ReadProductPort.class);
        WriteProductBatchPort batches = mock(WriteProductBatchPort.class);
        WriteStockAdjustmentPort adjustments = mock(WriteStockAdjustmentPort.class);
        ReadStockAdjustmentPort adjustmentReads = mock(ReadStockAdjustmentPort.class);
        StaffDirectory staff = mock(StaffDirectory.class);
        InventoryAccess access = mock(InventoryAccess.class);
        OutboxRecorder outbox = mock(OutboxRecorder.class);
        Clock clock = Clock.fixed(
                Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC
        );
        BranchRef branch = new BranchRef(10L, "BR-001", "Central", true);
        StaffPrincipalRef actor = new StaffPrincipalRef(
                20L, 30L, "STF-001", "Inventory Staff"
        );
        LocalDate expired = LocalDate.of(2026, 8, 7);
        when(access.requireManage("subject", branch.code()))
                .thenReturn(new InventoryAccess.ManagedBranch(branch, actor));
        when(products.findBySku("SKU-001")).thenReturn(Optional.of(product(true)));
        when(batches.adjustBatch(new WriteProductBatchPort.BatchAdjustment(
                40L, branch.id(), "LOT-OLD", expired, -2
        ))).thenReturn(Optional.of(new WriteProductBatchPort.MutatedBatch(50L, 0)));
        when(adjustments.recordAdjustment(new WriteStockAdjustmentPort.NewAdjustment(
                40L, branch.id(), 50L, -2, "Destroy expired goods", actor.id()
        ))).thenReturn(Optional.of(
                new WriteStockAdjustmentPort.InsertedAdjustment(
                        60L, "ADJ-000001", 0
                )
        ));
        when(adjustmentReads.findAdjustmentByCode("ADJ-000001"))
                .thenReturn(Optional.of(adjustment(expired)));
        when(staff.findRefById(actor.id())).thenReturn(Optional.of(
                new StaffRef(actor.id(), actor.employeeCode(), actor.fullName())
        ));
        StockAdjustmentCommandService service = new StockAdjustmentCommandService(
                products,
                batches,
                adjustments,
                adjustmentReads,
                staff,
                access,
                outbox,
                mock(AuditRecorder.class),
                clock
        );

        var result = service.create(CreateStockAdjustmentCommand.from(
                branch.code(),
                "SKU-001",
                "LOT-OLD",
                expired,
                -2,
                "Destroy expired goods",
                "subject"
        ));

        assertEquals("ADJ-000001", result.code());
        assertEquals(-2, result.quantityDelta());
        verify(batches).adjustBatch(new WriteProductBatchPort.BatchAdjustment(
                40L, branch.id(), "LOT-OLD", expired, -2
        ));
    }

    private static ReadProductPort.ProductSource product(boolean trackBatch) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-08T03:00:00Z");
        return new ReadProductPort.ProductSource(
                40L,
                "SKU-001",
                "Milk",
                "Drink",
                ProductType.PANTRY,
                1L,
                "PAR-001",
                "Supplier",
                new BigDecimal("10000.00"),
                "VND",
                trackBatch,
                true,
                now,
                now
        );
    }

    private static ReadStockAdjustmentPort.StockAdjustmentSource adjustment(
            LocalDate ignoredExpiry
    ) {
        return new ReadStockAdjustmentPort.StockAdjustmentSource(
                60L,
                "ADJ-000001",
                40L,
                "SKU-001",
                "Milk",
                10L,
                "LOT-OLD",
                -2,
                "Destroy expired goods",
                20L,
                OffsetDateTime.parse("2026-08-08T03:00:00Z")
        );
    }
}
