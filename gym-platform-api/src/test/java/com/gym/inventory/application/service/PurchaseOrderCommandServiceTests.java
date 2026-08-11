package com.gym.inventory.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.command.PurchaseOrderActionCommand;
import com.gym.inventory.application.command.ReceivePurchaseOrderCommand;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadPurchaseOrderPort;
import com.gym.inventory.application.port.out.WriteInventoryStockPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WritePurchaseOrderPort;
import com.gym.inventory.domain.PurchaseOrderStatus;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PurchaseOrderCommandServiceTests {
    private static final String ORDER_CODE = "PO-000001";
    private static final BranchRef BRANCH = new BranchRef(10L, "BR-001", "Central", true);
    private static final StaffPrincipalRef ACTOR = new StaffPrincipalRef(
            20L,
            30L,
            "STF-001",
            "Inventory Staff"
    );

    private ReadPurchaseOrderPort readOrderPort;
    private WritePurchaseOrderPort writeOrderPort;
    private WriteInventoryStockPort writeStockPort;
    private InventoryAccess access;
    private PurchaseOrderCommandService service;

    @BeforeEach
    void setUp() {
        readOrderPort = mock(ReadPurchaseOrderPort.class);
        writeOrderPort = mock(WritePurchaseOrderPort.class);
        writeStockPort = mock(WriteInventoryStockPort.class);
        access = mock(InventoryAccess.class);
        service = new PurchaseOrderCommandService(
                readOrderPort,
                writeOrderPort,
                mock(ReadProductPartnerPort.class),
                mock(ReadProductPort.class),
                writeStockPort,
                mock(WriteProductBatchPort.class),
                access,
                mock(OutboxRecorder.class),
                mock(AuditRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );
        when(access.requireBranchById(BRANCH.id())).thenReturn(BRANCH);
        when(access.requireManage("subject", BRANCH.code()))
                .thenReturn(new InventoryAccess.ManagedBranch(BRANCH, ACTOR));
    }

    @Test
    void receivingOrderAddsEachItemToStockExactlyOnce() {
        ReadPurchaseOrderPort.PurchaseOrderSource ordered = order(
                PurchaseOrderStatus.ORDERED
        );
        ReadPurchaseOrderPort.PurchaseOrderSource received = order(
                PurchaseOrderStatus.RECEIVED
        );
        ReadPurchaseOrderPort.PurchaseOrderItemSource item = item();
        when(readOrderPort.findPurchaseOrderByCode(ORDER_CODE))
                .thenReturn(Optional.of(ordered), Optional.of(received));
        when(readOrderPort.listItems(ordered.id())).thenReturn(List.of(item));
        when(writeOrderPort.claimReceipt(ORDER_CODE)).thenReturn(1);
        when(writeStockPort.receivePurchaseOrderItem(any()))
                .thenReturn(new WriteInventoryStockPort.ReceivedStock(8));

        var result = service.receive(receiveCommand());

        assertEquals("RECEIVED", result.status());
        verify(writeStockPort).receivePurchaseOrderItem(
                new WriteInventoryStockPort.PurchaseOrderReceipt(
                        item.id(),
                        item.productId(),
                        BRANCH.id(),
                        item.quantity(),
                        ACTOR.id()
                )
        );
    }

    @Test
    void concurrentSecondReceiptCannotAddStock() {
        when(readOrderPort.findPurchaseOrderByCode(ORDER_CODE))
                .thenReturn(Optional.of(order(PurchaseOrderStatus.ORDERED)));
        when(writeOrderPort.claimReceipt(ORDER_CODE)).thenReturn(0);

        assertThrows(
                DomainException.class,
                () -> service.receive(receiveCommand())
        );

        verify(writeStockPort, never()).receivePurchaseOrderItem(any());
    }

    @Test
    void alreadyReceivedOrderCannotBeReceivedAgain() {
        when(readOrderPort.findPurchaseOrderByCode(ORDER_CODE))
                .thenReturn(Optional.of(order(PurchaseOrderStatus.RECEIVED)));

        assertThrows(
                DomainException.class,
                () -> service.receive(receiveCommand())
        );

        verify(writeOrderPort, never()).claimReceipt(ORDER_CODE);
        verify(writeStockPort, never()).receivePurchaseOrderItem(any());
    }

    private static ReadPurchaseOrderPort.PurchaseOrderSource order(
            PurchaseOrderStatus status
    ) {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-08T03:00:00Z");
        return new ReadPurchaseOrderPort.PurchaseOrderSource(
                40L,
                ORDER_CODE,
                50L,
                "PAR-000001",
                "Supplier",
                BRANCH.id(),
                status,
                new BigDecimal("250000.00"),
                now,
                now
        );
    }

    private static ReadPurchaseOrderPort.PurchaseOrderItemSource item() {
        return new ReadPurchaseOrderPort.PurchaseOrderItemSource(
                60L,
                40L,
                70L,
                "SKU-000001",
                "Protein Bar",
                false,
                8,
                new BigDecimal("31250.00"),
                new BigDecimal("250000.00")
        );
    }

    private static ReceivePurchaseOrderCommand receiveCommand() {
        return ReceivePurchaseOrderCommand.from(
                ORDER_CODE,
                List.of(),
                "subject"
        );
    }
}
