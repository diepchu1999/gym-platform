package com.gym.inventory.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.command.CreateStockTransferCommand;
import com.gym.inventory.application.command.StockTransferActionCommand;
import com.gym.inventory.application.port.in.ManageStockTransferUseCase;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadStockTransferPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WriteStockTransferPort;
import com.gym.inventory.application.view.StockTransferDetail;
import com.gym.inventory.domain.FefoBatchAllocator;
import com.gym.inventory.domain.InventoryBusinessTime;
import com.gym.inventory.domain.StockTransferStatus;
import com.gym.inventory.domain.StockTransferTransitionPolicy;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class StockTransferCommandService implements ManageStockTransferUseCase {
    private final ReadStockTransferPort readTransferPort;
    private final WriteStockTransferPort writeTransferPort;
    private final ReadProductPort readProductPort;
    private final ReadProductBatchPort readBatchPort;
    private final WriteProductBatchPort writeBatchPort;
    private final StaffDirectory staffDirectory;
    private final InventoryAccess access;
    private final OutboxRecorder outboxRecorder;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    StockTransferCommandService(
            ReadStockTransferPort readTransferPort,
            WriteStockTransferPort writeTransferPort,
            ReadProductPort readProductPort,
            ReadProductBatchPort readBatchPort,
            WriteProductBatchPort writeBatchPort,
            StaffDirectory staffDirectory,
            InventoryAccess access,
            OutboxRecorder outboxRecorder,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readTransferPort = readTransferPort;
        this.writeTransferPort = writeTransferPort;
        this.readProductPort = readProductPort;
        this.readBatchPort = readBatchPort;
        this.writeBatchPort = writeBatchPort;
        this.staffDirectory = staffDirectory;
        this.access = access;
        this.outboxRecorder = outboxRecorder;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public StockTransferDetail create(CreateStockTransferCommand command) {
        InventoryAccess.ManagedBranch source = access.requireManage(
                command.keycloakUserId(), command.fromBranchCode()
        );
        BranchRef destination = access.requireActiveBranch(command.toBranchCode());
        ReadProductPort.ProductSource product = requireProduct(command.productSku());
        WriteStockTransferPort.InsertedTransfer inserted = writeTransferPort.create(
                new WriteStockTransferPort.NewTransfer(
                        product.id(),
                        source.branch().id(),
                        destination.id(),
                        command.quantity(),
                        source.actor().id()
                )
        );
        recordEvent(
                inserted.id(), inserted.code(), "StockTransferCreated", null,
                StockTransferStatus.DRAFT, source.branch().id(), product.sku(),
                command.quantity(), source.actor()
        );
        return reload(inserted.code());
    }

    @Override
    @Transactional
    public StockTransferDetail dispatch(StockTransferActionCommand command) {
        ReadStockTransferPort.StockTransferSource transfer = requireTransfer(
                command.transferCode()
        );
        InventoryAccess.ManagedBranch source = requireSourceManage(command, transfer);
        StockTransferTransitionPolicy.requireCanDispatch(transfer.status());
        if (writeTransferPort.claimDispatch(transfer.code()) == 0) {
            throw concurrentlyModified(transfer.code());
        }

        if (transfer.trackBatch()) {
            dispatchTrackedBatches(transfer);
        }
        WriteStockTransferPort.TransferStockChange stockChange = stockChange(
                transfer,
                transfer.fromBranchId(),
                source.actor()
        );
        writeTransferPort.recordTransferOut(stockChange).orElseThrow(() ->
                DomainException.conflict(
                        "Insufficient source stock for transfer " + transfer.code()
                )
        );
        recordEvent(
                transfer.id(), transfer.code(), "StockTransferDispatched", transfer.status(),
                StockTransferStatus.IN_TRANSIT, transfer.fromBranchId(), transfer.productSku(),
                transfer.quantity(), source.actor()
        );
        return reload(transfer.code());
    }

    @Override
    @Transactional
    public StockTransferDetail complete(StockTransferActionCommand command) {
        ReadStockTransferPort.StockTransferSource transfer = requireTransfer(
                command.transferCode()
        );
        InventoryAccess.ManagedBranch destination = access.requireManage(
                command.keycloakUserId(),
                access.requireBranchById(transfer.toBranchId()).code()
        );
        StockTransferTransitionPolicy.requireCanComplete(transfer.status());
        if (writeTransferPort.claimCompletion(transfer.code()) == 0) {
            throw concurrentlyModified(transfer.code());
        }
        if (transfer.trackBatch()) {
            receiveTrackedBatches(transfer);
        }
        writeTransferPort.recordTransferIn(stockChange(
                transfer,
                transfer.toBranchId(),
                destination.actor()
        ));
        recordEvent(
                transfer.id(), transfer.code(), "StockTransferCompleted", transfer.status(),
                StockTransferStatus.COMPLETED, transfer.toBranchId(), transfer.productSku(),
                transfer.quantity(), destination.actor()
        );
        return reload(transfer.code());
    }

    @Override
    @Transactional
    public StockTransferDetail cancel(StockTransferActionCommand command) {
        ReadStockTransferPort.StockTransferSource transfer = requireTransfer(
                command.transferCode()
        );
        InventoryAccess.ManagedBranch source = requireSourceManage(command, transfer);
        StockTransferTransitionPolicy.requireCanCancel(transfer.status());
        WriteStockTransferPort.CancellationClaim claim = writeTransferPort
                .claimCancellation(transfer.code())
                .orElseThrow(() -> concurrentlyModified(transfer.code()));
        if (claim.previousStatus() == StockTransferStatus.IN_TRANSIT) {
            if (transfer.trackBatch()) {
                restoreTrackedBatches(transfer);
            }
            writeTransferPort.recordReturn(stockChange(
                    transfer,
                    transfer.fromBranchId(),
                    source.actor()
            ));
        }
        recordEvent(
                transfer.id(), transfer.code(), "StockTransferCancelled", transfer.status(),
                StockTransferStatus.CANCELLED, transfer.fromBranchId(), transfer.productSku(),
                transfer.quantity(), source.actor()
        );
        return reload(transfer.code());
    }

    private void dispatchTrackedBatches(
            ReadStockTransferPort.StockTransferSource transfer
    ) {
        LocalDate today = LocalDate.now(clock.withZone(
                InventoryBusinessTime.BUSINESS_ZONE
        ));
        List<FefoBatchAllocator.Allocation> allocations = FefoBatchAllocator.allocate(
                readBatchPort.lockIssuableFefo(
                        transfer.productId(),
                        transfer.fromBranchId(),
                        today
                ),
                transfer.quantity(),
                today
        );
        for (FefoBatchAllocator.Allocation allocation : allocations) {
            writeBatchPort.deductTransferBatch(
                    new WriteProductBatchPort.TransferBatchDeduction(
                            transfer.id(), allocation
                    )
            ).orElseThrow(() -> DomainException.conflict(
                    "Batch stock changed while dispatching transfer " + transfer.code()
            ));
        }
    }

    private void receiveTrackedBatches(
            ReadStockTransferPort.StockTransferSource transfer
    ) {
        List<ReadStockTransferPort.StockTransferBatchSource> batches =
                requireTransferBatches(transfer);
        for (ReadStockTransferPort.StockTransferBatchSource batch : batches) {
            writeBatchPort.receiveTransferredBatch(
                    new WriteProductBatchPort.TransferBatchReceipt(
                            transfer.productId(),
                            transfer.toBranchId(),
                            batch.batchNo(),
                            batch.expiryDate(),
                            batch.quantity()
                    )
            ).orElseThrow(() -> DomainException.conflict(
                    "Destination batch " + batch.batchNo()
                            + " has a different expiry date"
            ));
        }
    }

    private void restoreTrackedBatches(
            ReadStockTransferPort.StockTransferSource transfer
    ) {
        for (ReadStockTransferPort.StockTransferBatchSource batch
                : requireTransferBatches(transfer)) {
            writeBatchPort.restoreTransferBatch(
                    new WriteProductBatchPort.TransferBatchRestoration(
                            batch.sourceBatchId(), batch.quantity()
                    )
            ).orElseThrow(() -> DomainException.conflict(
                    "Source batch no longer exists for transfer " + transfer.code()
            ));
        }
    }

    private List<ReadStockTransferPort.StockTransferBatchSource> requireTransferBatches(
            ReadStockTransferPort.StockTransferSource transfer
    ) {
        List<ReadStockTransferPort.StockTransferBatchSource> batches =
                readTransferPort.listBatches(transfer.id());
        if (batches.isEmpty()) {
            throw DomainException.conflict(
                    "Tracked transfer has no batch details: " + transfer.code()
            );
        }
        return batches;
    }

    private InventoryAccess.ManagedBranch requireSourceManage(
            StockTransferActionCommand command,
            ReadStockTransferPort.StockTransferSource transfer
    ) {
        BranchRef source = access.requireBranchById(transfer.fromBranchId());
        return access.requireManage(command.keycloakUserId(), source.code());
    }

    private ReadProductPort.ProductSource requireProduct(String sku) {
        return readProductPort.findBySku(sku)
                .orElseThrow(() -> DomainException.notFound(
                        "Product not found: " + sku
                ));
    }

    private ReadStockTransferPort.StockTransferSource requireTransfer(String code) {
        return readTransferPort.findTransferByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Stock transfer not found: " + code
                ));
    }

    private StockTransferDetail reload(String code) {
        ReadStockTransferPort.StockTransferSource source = requireTransfer(code);
        BranchRef from = access.requireBranchById(source.fromBranchId());
        BranchRef to = access.requireBranchById(source.toBranchId());
        StaffRef actor = staffDirectory.findRefById(source.createdBy()).orElse(null);
        return InventoryAssemblers.transfer(
                source,
                readTransferPort.listBatches(source.id()),
                from,
                to,
                actor
        );
    }

    private static WriteStockTransferPort.TransferStockChange stockChange(
            ReadStockTransferPort.StockTransferSource transfer,
            long branchId,
            StaffPrincipalRef actor
    ) {
        return new WriteStockTransferPort.TransferStockChange(
                transfer.id(),
                transfer.productId(),
                branchId,
                transfer.quantity(),
                actor.id()
        );
    }

    private void recordEvent(
            long id,
            String code,
            String eventType,
            StockTransferStatus previousStatus,
            StockTransferStatus newStatus,
            long auditBranchId,
            String productSku,
            int quantity,
            StaffPrincipalRef actor
    ) {
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                toAuditAction(eventType),
                "STOCK_TRANSFER",
                id,
                code,
                auditBranchId,
                previousStatus == null ? null : new StockTransferAuditSnapshot(
                        previousStatus,
                        productSku,
                        quantity
                ),
                new StockTransferAuditSnapshot(
                        newStatus,
                        productSku,
                        quantity
                )
        ));
        outboxRecorder.record(
                "stock_transfer",
                id,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "stockTransferCode", code,
                        "actorEmployeeCode", actor.employeeCode(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }

    private static String toAuditAction(String eventType) {
        return switch (eventType) {
            case "StockTransferCreated" -> "STOCK_TRANSFER_CREATED";
            case "StockTransferDispatched" -> "STOCK_TRANSFER_DISPATCHED";
            case "StockTransferCompleted" -> "STOCK_TRANSFER_COMPLETED";
            case "StockTransferCancelled" -> "STOCK_TRANSFER_CANCELLED";
            default -> throw new IllegalArgumentException("Unsupported stock transfer event: " + eventType);
        };
    }

    private record StockTransferAuditSnapshot(
            StockTransferStatus status,
            String productSku,
            int quantity
    ) {
    }

    private static DomainException concurrentlyModified(String code) {
        return DomainException.conflict(
                "Stock transfer was concurrently modified or already processed: " + code
        );
    }
}
