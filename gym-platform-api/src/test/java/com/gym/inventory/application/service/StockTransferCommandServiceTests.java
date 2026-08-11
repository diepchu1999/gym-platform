package com.gym.inventory.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.command.StockTransferActionCommand;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadStockTransferPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WriteStockTransferPort;
import com.gym.inventory.domain.StockTransferStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StockTransferCommandServiceTests {
    private static final BranchRef SOURCE = new BranchRef(
            10L, "BR-SOURCE", "Source", true
    );
    private static final BranchRef DESTINATION = new BranchRef(
            11L, "BR-DEST", "Destination", true
    );
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            20L, 30L, "STF-001", "Inventory Staff"
    );

    private ReadStockTransferPort reads;
    private WriteStockTransferPort writes;
    private InventoryAccess access;
    private StockTransferCommandService service;

    @BeforeEach
    void setUp() {
        reads = mock(ReadStockTransferPort.class);
        writes = mock(WriteStockTransferPort.class);
        access = mock(InventoryAccess.class);
        StaffDirectory staff = mock(StaffDirectory.class);
        when(access.requireBranchById(SOURCE.id())).thenReturn(SOURCE);
        when(access.requireBranchById(DESTINATION.id())).thenReturn(DESTINATION);
        when(access.requireManage("subject", SOURCE.code()))
                .thenReturn(new InventoryAccess.ManagedBranch(SOURCE, ACTOR));
        when(staff.findRefById(ACTOR.id())).thenReturn(Optional.of(
                new StaffRef(ACTOR.id(), ACTOR.employeeCode(), ACTOR.fullName())
        ));
        when(reads.listBatches(any(Long.class))).thenReturn(List.of());
        service = new StockTransferCommandService(
                reads,
                writes,
                mock(ReadProductPort.class),
                mock(ReadProductBatchPort.class),
                mock(WriteProductBatchPort.class),
                staff,
                access,
                mock(OutboxRecorder.class),
                mock(AuditRecorder.class),
                Clock.fixed(
                        Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC
                )
        );
    }

    @Test
    void twoTransfersCompetingForLastStockHaveExactlyOneWinner() {
        var firstDraft = transfer("TRF-000001", StockTransferStatus.DRAFT);
        var firstInTransit = transfer("TRF-000001", StockTransferStatus.IN_TRANSIT);
        var secondDraft = transfer("TRF-000002", StockTransferStatus.DRAFT);
        when(reads.findTransferByCode("TRF-000001"))
                .thenReturn(Optional.of(firstDraft), Optional.of(firstInTransit));
        when(reads.findTransferByCode("TRF-000002"))
                .thenReturn(Optional.of(secondDraft));
        when(writes.claimDispatch("TRF-000001")).thenReturn(1);
        when(writes.claimDispatch("TRF-000002")).thenReturn(1);
        when(writes.recordTransferOut(any()))
                .thenReturn(Optional.of(new WriteStockTransferPort.ChangedStock(0)))
                .thenReturn(Optional.empty());

        var winner = service.dispatch(StockTransferActionCommand.from(
                "TRF-000001", "subject"
        ));
        assertEquals("IN_TRANSIT", winner.status());

        assertThrows(
                DomainException.class,
                () -> service.dispatch(StockTransferActionCommand.from(
                        "TRF-000002", "subject"
                ))
        );
    }

    private static ReadStockTransferPort.StockTransferSource transfer(
            String code,
            StockTransferStatus status
    ) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-08T03:00:00Z");
        return new ReadStockTransferPort.StockTransferSource(
                code.endsWith("1") ? 41L : 42L,
                code,
                50L,
                "SKU-001",
                "Protein",
                false,
                SOURCE.id(),
                DESTINATION.id(),
                5,
                status,
                ACTOR.id(),
                now,
                status == StockTransferStatus.IN_TRANSIT ? now : null,
                null,
                null
        );
    }
}
