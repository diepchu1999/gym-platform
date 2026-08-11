package com.gym.inventory.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.command.CreatePurchaseOrderCommand;
import com.gym.inventory.application.command.PurchaseOrderActionCommand;
import com.gym.inventory.application.command.ReceivePurchaseOrderCommand;
import com.gym.inventory.application.port.in.ManagePurchaseOrderUseCase;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadPurchaseOrderPort;
import com.gym.inventory.application.port.out.WriteInventoryStockPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WritePurchaseOrderPort;
import com.gym.inventory.application.view.PurchaseOrderDetail;
import com.gym.inventory.domain.ProductPartnerType;
import com.gym.inventory.domain.PurchaseOrderAmountPolicy;
import com.gym.inventory.domain.PurchaseOrderTransitionPolicy;
import com.gym.inventory.domain.PurchaseOrderStatus;
import com.gym.inventory.domain.BatchStockInvariant;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class PurchaseOrderCommandService implements ManagePurchaseOrderUseCase {
    private final ReadPurchaseOrderPort readOrderPort;
    private final WritePurchaseOrderPort writeOrderPort;
    private final ReadProductPartnerPort readPartnerPort;
    private final ReadProductPort readProductPort;
    private final WriteInventoryStockPort writeStockPort;
    private final WriteProductBatchPort writeBatchPort;
    private final InventoryAccess access;
    private final OutboxRecorder outboxRecorder;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    PurchaseOrderCommandService(
            ReadPurchaseOrderPort readOrderPort,
            WritePurchaseOrderPort writeOrderPort,
            ReadProductPartnerPort readPartnerPort,
            ReadProductPort readProductPort,
            WriteInventoryStockPort writeStockPort,
            WriteProductBatchPort writeBatchPort,
            InventoryAccess access,
            OutboxRecorder outboxRecorder,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readOrderPort = readOrderPort;
        this.writeOrderPort = writeOrderPort;
        this.readPartnerPort = readPartnerPort;
        this.readProductPort = readProductPort;
        this.writeStockPort = writeStockPort;
        this.writeBatchPort = writeBatchPort;
        this.access = access;
        this.outboxRecorder = outboxRecorder;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PurchaseOrderDetail create(CreatePurchaseOrderCommand command) {
        InventoryAccess.ManagedBranch managed = access.requireManage(
                command.keycloakUserId(),
                command.branchCode()
        );
        ReadProductPartnerPort.ProductPartnerSource partner = requireSupplier(
                command.partnerCode()
        );
        Map<String, ReadProductPort.ProductSource> products = productsBySku(command);
        List<WritePurchaseOrderPort.NewPurchaseOrderItem> items = command.items().stream()
                .map(item -> toWriteItem(item, products, partner))
                .toList();
        BigDecimal total = PurchaseOrderAmountPolicy.total(
                items.stream().map(WritePurchaseOrderPort.NewPurchaseOrderItem::lineAmount).toList()
        );
        WritePurchaseOrderPort.InsertedPurchaseOrder inserted =
                writeOrderPort.createPurchaseOrder(new WritePurchaseOrderPort.NewPurchaseOrder(
                        partner.id(),
                        managed.branch().id(),
                        total,
                        items
                ));
        recordEvent(
                inserted.id(),
                inserted.code(),
                "PurchaseOrderCreated",
                null,
                PurchaseOrderStatus.DRAFT,
                managed.branch().id(),
                partner.code(),
                total,
                managed.actor()
        );
        return reload(inserted.code(), managed.branch());
    }

    @Override
    @Transactional
    public PurchaseOrderDetail order(PurchaseOrderActionCommand command) {
        ReadPurchaseOrderPort.PurchaseOrderSource order = requireOrder(
                command.purchaseOrderCode()
        );
        InventoryAccess.ManagedBranch managed = requireManage(
                command.keycloakUserId(), order
        );
        PurchaseOrderTransitionPolicy.requireCanOrder(order.status());
        if (writeOrderPort.markOrdered(order.code()) == 0) {
            throw concurrentlyModified(order.code());
        }
        recordEvent(
                order.id(), order.code(), "PurchaseOrderOrdered", order.status(),
                PurchaseOrderStatus.ORDERED, managed.branch().id(), order.partnerCode(),
                order.totalAmount(), managed.actor()
        );
        return reload(order.code(), managed.branch());
    }

    @Override
    @Transactional
    public PurchaseOrderDetail receive(ReceivePurchaseOrderCommand command) {
        ReadPurchaseOrderPort.PurchaseOrderSource order = requireOrder(
                command.purchaseOrderCode()
        );
        InventoryAccess.ManagedBranch managed = requireManage(
                command.keycloakUserId(), order
        );
        PurchaseOrderTransitionPolicy.requireCanReceive(order.status());
        List<ReadPurchaseOrderPort.PurchaseOrderItemSource> items =
                readOrderPort.listItems(order.id());
        if (items.isEmpty()) {
            throw DomainException.conflict(
                    "Purchase order has no items to receive: " + order.code()
            );
        }
        Map<String, List<ReceivePurchaseOrderCommand.BatchAllocation>> batches =
                command.batches().stream().collect(Collectors.groupingBy(
                        ReceivePurchaseOrderCommand.BatchAllocation::productSku
                ));
        validateReceiptBatches(items, batches);
        if (writeOrderPort.claimReceipt(order.code()) == 0) {
            throw concurrentlyModified(order.code());
        }
        for (ReadPurchaseOrderPort.PurchaseOrderItemSource item : items) {
            if (item.trackBatch()) {
                receiveBatches(item, order.branchId(), batches.get(item.productSku()));
            }
            writeStockPort.receivePurchaseOrderItem(
                    new WriteInventoryStockPort.PurchaseOrderReceipt(
                            item.id(),
                            item.productId(),
                            order.branchId(),
                            item.quantity(),
                            managed.actor().id()
                    )
            );
        }
        recordEvent(
                order.id(), order.code(), "PurchaseOrderReceived", order.status(),
                PurchaseOrderStatus.RECEIVED, managed.branch().id(), order.partnerCode(),
                order.totalAmount(), managed.actor()
        );
        return reload(order.code(), managed.branch());
    }

    private void receiveBatches(
            ReadPurchaseOrderPort.PurchaseOrderItemSource item,
            long branchId,
            List<ReceivePurchaseOrderCommand.BatchAllocation> batches
    ) {
        for (ReceivePurchaseOrderCommand.BatchAllocation batch : batches) {
            writeBatchPort.receivePurchaseOrderBatch(
                    new WriteProductBatchPort.PurchaseOrderBatchReceipt(
                            item.productId(),
                            branchId,
                            batch.batchNo(),
                            batch.expiryDate(),
                            batch.quantity()
                    )
            ).orElseThrow(() -> DomainException.conflict(
                    "Batch " + batch.batchNo() + " for product " + item.productSku()
                            + " already has a different expiry date"
            ));
        }
    }

    private static void validateReceiptBatches(
            List<ReadPurchaseOrderPort.PurchaseOrderItemSource> items,
            Map<String, List<ReceivePurchaseOrderCommand.BatchAllocation>> batches
    ) {
        Map<String, ReadPurchaseOrderPort.PurchaseOrderItemSource> bySku = items.stream()
                .collect(Collectors.toMap(
                        ReadPurchaseOrderPort.PurchaseOrderItemSource::productSku,
                        Function.identity()
                ));
        Set<String> unknown = batches.keySet().stream()
                .filter(sku -> !bySku.containsKey(sku))
                .collect(Collectors.toSet());
        if (!unknown.isEmpty()) {
            throw DomainException.validation(
                    "Batch allocation contains product not in purchase order: "
                            + unknown.iterator().next()
            );
        }
        for (ReadPurchaseOrderPort.PurchaseOrderItemSource item : items) {
            List<ReceivePurchaseOrderCommand.BatchAllocation> allocations =
                    batches.getOrDefault(item.productSku(), List.of());
            if (!item.trackBatch() && !allocations.isEmpty()) {
                throw DomainException.validation(
                        "Product " + item.productSku() + " does not track batches"
                );
            }
            if (item.trackBatch()) {
                BatchStockInvariant.requireReceiptMatchesStockDelta(
                        item.quantity(),
                        allocations.stream()
                                .map(ReceivePurchaseOrderCommand.BatchAllocation::quantity)
                                .toList()
                );
            }
        }
    }

    private InventoryAccess.ManagedBranch requireManage(
            String keycloakUserId,
            ReadPurchaseOrderPort.PurchaseOrderSource order
    ) {
        BranchRef ownerBranch = access.requireBranchById(order.branchId());
        InventoryAccess.ManagedBranch managed = access.requireManage(
                keycloakUserId,
                ownerBranch.code()
        );
        return managed;
    }

    private ReadProductPartnerPort.ProductPartnerSource requireSupplier(String code) {
        ReadProductPartnerPort.ProductPartnerSource partner = readPartnerPort
                .findPartnerByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "partnerCode not found: " + code
                ));
        if (!partner.active() || partner.type() != ProductPartnerType.PARTNER) {
            throw DomainException.validation(
                    "Purchase order requires an active PARTNER: " + code
            );
        }
        return partner;
    }

    private Map<String, ReadProductPort.ProductSource> productsBySku(
            CreatePurchaseOrderCommand command
    ) {
        List<String> skus = command.items().stream()
                .map(CreatePurchaseOrderCommand.Item::productSku)
                .toList();
        Map<String, ReadProductPort.ProductSource> products = new HashMap<>();
        for (ReadProductPort.ProductSource product : readProductPort.findBySkus(skus)) {
            products.put(product.sku(), product);
        }
        if (products.size() != skus.size()) {
            String missing = skus.stream().filter(sku -> !products.containsKey(sku))
                    .findFirst()
                    .orElse("unknown");
            throw DomainException.validation("productSku not found: " + missing);
        }
        return products;
    }

    private static WritePurchaseOrderPort.NewPurchaseOrderItem toWriteItem(
            CreatePurchaseOrderCommand.Item item,
            Map<String, ReadProductPort.ProductSource> products,
            ReadProductPartnerPort.ProductPartnerSource partner
    ) {
        ReadProductPort.ProductSource product = products.get(item.productSku());
        if (!product.active()) {
            throw DomainException.validation("Product is inactive: " + product.sku());
        }
        if (product.partnerId() == null || product.partnerId() != partner.id()) {
            throw DomainException.validation(
                    "Product " + product.sku()
                            + " is not supplied by partner " + partner.code()
            );
        }
        return new WritePurchaseOrderPort.NewPurchaseOrderItem(
                product.id(),
                item.quantity(),
                item.unitCost(),
                item.lineAmount()
        );
    }

    private ReadPurchaseOrderPort.PurchaseOrderSource requireOrder(String code) {
        return readOrderPort.findPurchaseOrderByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Purchase order not found: " + code
                ));
    }

    private PurchaseOrderDetail reload(String code, BranchRef branch) {
        ReadPurchaseOrderPort.PurchaseOrderSource order = requireOrder(code);
        return InventoryAssemblers.purchaseOrder(
                order,
                readOrderPort.listItems(order.id()),
                branch
        );
    }

    private void recordEvent(
            long id,
            String code,
            String eventType,
            PurchaseOrderStatus previousStatus,
            PurchaseOrderStatus newStatus,
            long branchId,
            String partnerCode,
            BigDecimal totalAmount,
            StaffPrincipalRef actor
    ) {
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                toAuditAction(eventType),
                "PURCHASE_ORDER",
                id,
                code,
                branchId,
                previousStatus == null ? null : new PurchaseOrderAuditSnapshot(
                        previousStatus,
                        partnerCode,
                        totalAmount
                ),
                new PurchaseOrderAuditSnapshot(
                        newStatus,
                        partnerCode,
                        totalAmount
                )
        ));
        outboxRecorder.record(
                "purchase_order",
                id,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "purchaseOrderCode", code,
                        "actorEmployeeCode", actor.employeeCode(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }

    private static String toAuditAction(String eventType) {
        return switch (eventType) {
            case "PurchaseOrderCreated" -> "PURCHASE_ORDER_CREATED";
            case "PurchaseOrderOrdered" -> "PURCHASE_ORDER_ORDERED";
            case "PurchaseOrderReceived" -> "PURCHASE_ORDER_RECEIVED";
            default -> throw new IllegalArgumentException("Unsupported purchase order event: " + eventType);
        };
    }

    private record PurchaseOrderAuditSnapshot(
            PurchaseOrderStatus status,
            String partnerCode,
            BigDecimal totalAmount
    ) {
    }

    private static DomainException concurrentlyModified(String code) {
        return DomainException.conflict(
                "Purchase order was concurrently modified or already processed: " + code
        );
    }
}
