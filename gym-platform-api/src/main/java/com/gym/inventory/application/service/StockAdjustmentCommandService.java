package com.gym.inventory.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.inventory.application.command.CreateStockAdjustmentCommand;
import com.gym.inventory.application.port.in.ManageStockAdjustmentUseCase;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadStockAdjustmentPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WriteStockAdjustmentPort;
import com.gym.inventory.application.view.StockAdjustmentDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class StockAdjustmentCommandService implements ManageStockAdjustmentUseCase {
    private final ReadProductPort readProductPort;
    private final WriteProductBatchPort writeBatchPort;
    private final WriteStockAdjustmentPort writeAdjustmentPort;
    private final ReadStockAdjustmentPort readAdjustmentPort;
    private final StaffDirectory staffDirectory;
    private final InventoryAccess access;
    private final OutboxRecorder outboxRecorder;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    StockAdjustmentCommandService(
            ReadProductPort readProductPort,
            WriteProductBatchPort writeBatchPort,
            WriteStockAdjustmentPort writeAdjustmentPort,
            ReadStockAdjustmentPort readAdjustmentPort,
            StaffDirectory staffDirectory,
            InventoryAccess access,
            OutboxRecorder outboxRecorder,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readProductPort = readProductPort;
        this.writeBatchPort = writeBatchPort;
        this.writeAdjustmentPort = writeAdjustmentPort;
        this.readAdjustmentPort = readAdjustmentPort;
        this.staffDirectory = staffDirectory;
        this.access = access;
        this.outboxRecorder = outboxRecorder;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public StockAdjustmentDetail create(CreateStockAdjustmentCommand command) {
        InventoryAccess.ManagedBranch managed = access.requireManage(
                command.keycloakUserId(), command.branchCode()
        );
        ReadProductPort.ProductSource product = readProductPort
                .findBySku(command.productSku())
                .orElseThrow(() -> DomainException.notFound(
                        "Product not found: " + command.productSku()
                ));
        validateBatchFields(product, command);
        Long batchId = product.trackBatch()
                ? adjustBatch(product, managed, command)
                : null;
        WriteStockAdjustmentPort.InsertedAdjustment inserted = writeAdjustmentPort
                .recordAdjustment(new WriteStockAdjustmentPort.NewAdjustment(
                        product.id(),
                        managed.branch().id(),
                        batchId,
                        command.quantityDelta(),
                        command.reason(),
                        managed.actor().id()
                ))
                .orElseThrow(() -> DomainException.conflict(
                        "Adjustment would make stock negative for product "
                                + product.sku()
                ));
        recordEvent(
                inserted.id(),
                inserted.code(),
                managed.branch().id(),
                product.sku(),
                command.batchNo(),
                command.quantityDelta(),
                managed.actor()
        );
        return reload(inserted.code(), managed);
    }

    private Long adjustBatch(
            ReadProductPort.ProductSource product,
            InventoryAccess.ManagedBranch managed,
            CreateStockAdjustmentCommand command
    ) {
        return writeBatchPort.adjustBatch(new WriteProductBatchPort.BatchAdjustment(
                product.id(),
                managed.branch().id(),
                command.batchNo(),
                command.expiryDate(),
                command.quantityDelta()
        )).orElseThrow(() -> DomainException.conflict(
                "Batch adjustment would make stock negative or conflicts with the "
                        + "declared expiry date for batch " + command.batchNo()
        )).id();
    }

    private static void validateBatchFields(
            ReadProductPort.ProductSource product,
            CreateStockAdjustmentCommand command
    ) {
        if (product.trackBatch() && command.batchNo() == null) {
            throw DomainException.validation(
                    "batchNo is required for batch-tracked product " + product.sku()
            );
        }
        if (!product.trackBatch()
                && (command.batchNo() != null || command.expiryDate() != null)) {
            throw DomainException.validation(
                    "batchNo and expiryDate are not allowed for non-batch product "
                            + product.sku()
            );
        }
    }

    private StockAdjustmentDetail reload(
            String code,
            InventoryAccess.ManagedBranch managed
    ) {
        ReadStockAdjustmentPort.StockAdjustmentSource source = readAdjustmentPort
                .findAdjustmentByCode(code)
                .orElseThrow(() -> DomainException.conflict(
                        "Created stock adjustment cannot be reloaded: " + code
                ));
        StaffRef actor = staffDirectory.findRefById(source.createdBy()).orElse(null);
        return InventoryAssemblers.adjustment(source, managed.branch(), actor);
    }

    private void recordEvent(
            long id,
            String code,
            long branchId,
            String productSku,
            String batchNo,
            int quantityDelta,
            StaffPrincipalRef actor
    ) {
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                "STOCK_ADJUSTMENT_CREATED",
                "STOCK_ADJUSTMENT",
                id,
                code,
                branchId,
                null,
                new StockAdjustmentAuditSnapshot(
                        productSku,
                        batchNo,
                        quantityDelta,
                        true
                )
        ));
        outboxRecorder.record(
                "stock_adjustment",
                id,
                "StockAdjusted",
                Map.of(
                        "eventVersion", 1,
                        "stockAdjustmentCode", code,
                        "actorEmployeeCode", actor.employeeCode(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }

    private record StockAdjustmentAuditSnapshot(
            String productSku,
            String batchNo,
            int quantityDelta,
            boolean reasonRecorded
    ) {
    }
}
