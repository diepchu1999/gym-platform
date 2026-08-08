package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadPurchaseOrderPort;
import com.gym.inventory.application.port.out.ReadStockAdjustmentPort;
import com.gym.inventory.application.port.out.ReadStockTransferPort;
import com.gym.inventory.application.view.InventoryStockListItem;
import com.gym.inventory.application.view.ProductDetail;
import com.gym.inventory.application.view.ProductPartnerDetail;
import com.gym.inventory.application.view.PurchaseOrderDetail;
import com.gym.inventory.application.view.PurchaseOrderItemDetail;
import com.gym.inventory.application.view.PurchaseOrderListItem;
import com.gym.inventory.application.view.StockMovementListItem;
import com.gym.inventory.application.view.ProductBatchListItem;
import com.gym.inventory.application.view.StockAdjustmentDetail;
import com.gym.inventory.application.view.StockTransferBatchDetail;
import com.gym.inventory.application.view.StockTransferDetail;
import com.gym.inventory.application.view.StockTransferListItem;
import com.gym.inventory.domain.BatchExpiryPolicy;
import com.gym.inventory.domain.StockLevelPolicy;
import com.gym.staff.api.StaffRef;

import java.util.List;
import java.time.LocalDate;

final class InventoryAssemblers {
    private InventoryAssemblers() {
    }

    static ProductPartnerDetail partner(ReadProductPartnerPort.ProductPartnerSource source) {
        return new ProductPartnerDetail(
                source.code(),
                source.name(),
                source.type().name(),
                source.contact(),
                source.active(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    static ProductDetail product(ReadProductPort.ProductSource source) {
        return new ProductDetail(
                source.sku(),
                source.name(),
                source.category(),
                source.productType().name(),
                source.partnerCode(),
                source.partnerName(),
                source.price(),
                source.currency(),
                source.trackBatch(),
                source.active(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    static PurchaseOrderDetail purchaseOrder(
            ReadPurchaseOrderPort.PurchaseOrderSource source,
            List<ReadPurchaseOrderPort.PurchaseOrderItemSource> items,
            BranchRef branch
    ) {
        return new PurchaseOrderDetail(
                source.code(),
                source.partnerCode(),
                source.partnerName(),
                branch.code(),
                branch.name(),
                source.status().name(),
                source.totalAmount(),
                items.stream().map(InventoryAssemblers::purchaseOrderItem).toList(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    static PurchaseOrderListItem purchaseOrderListItem(
            ReadPurchaseOrderPort.PurchaseOrderListSource source,
            BranchRef branch
    ) {
        return new PurchaseOrderListItem(
                source.code(),
                source.partnerCode(),
                source.partnerName(),
                branch.code(),
                branch.name(),
                source.status().name(),
                source.itemCount(),
                source.totalAmount(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    static InventoryStockListItem stock(
            ReadInventoryStockPort.InventoryStockSource source,
            BranchRef branch
    ) {
        return new InventoryStockListItem(
                branch.code(),
                branch.name(),
                source.productSku(),
                source.productName(),
                source.productType().name(),
                source.quantity(),
                source.lowStockThreshold(),
                StockLevelPolicy.isLowStock(
                        source.quantity(),
                        source.lowStockThreshold()
                ),
                source.trackBatch(),
                source.productActive(),
                source.updatedAt()
        );
    }

    static StockMovementListItem movement(
            ReadInventoryStockPort.StockMovementSource source,
            BranchRef branch,
            StaffRef actor
    ) {
        return new StockMovementListItem(
                branch.code(),
                branch.name(),
                source.productSku(),
                source.productName(),
                source.movementType().name(),
                source.quantity(),
                source.referenceType(),
                source.referenceCode(),
                actor == null ? null : actor.employeeCode(),
                actor == null ? null : actor.fullName(),
                source.createdAt()
        );
    }

    static ProductBatchListItem batch(
            ReadProductBatchPort.ProductBatchSource source,
            BranchRef branch,
            LocalDate transactionDate
    ) {
        return new ProductBatchListItem(
                source.productSku(),
                source.productName(),
                branch.code(),
                branch.name(),
                source.batchNo(),
                source.expiryDate(),
                source.quantity(),
                !BatchExpiryPolicy.canIssue(source.expiryDate(), transactionDate),
                source.updatedAt()
        );
    }

    static StockTransferDetail transfer(
            ReadStockTransferPort.StockTransferSource source,
            List<ReadStockTransferPort.StockTransferBatchSource> batches,
            BranchRef fromBranch,
            BranchRef toBranch,
            StaffRef actor
    ) {
        return new StockTransferDetail(
                source.code(),
                source.productSku(),
                source.productName(),
                source.trackBatch(),
                fromBranch.code(),
                fromBranch.name(),
                toBranch.code(),
                toBranch.name(),
                source.quantity(),
                source.status().name(),
                actor == null ? null : actor.employeeCode(),
                batches.stream().map(batch -> new StockTransferBatchDetail(
                        batch.batchNo(),
                        batch.expiryDate(),
                        batch.quantity()
                )).toList(),
                source.createdAt(),
                source.dispatchedAt(),
                source.completedAt(),
                source.cancelledAt()
        );
    }

    static StockTransferListItem transferListItem(
            ReadStockTransferPort.StockTransferSource source,
            BranchRef fromBranch,
            BranchRef toBranch
    ) {
        return new StockTransferListItem(
                source.code(),
                source.productSku(),
                source.productName(),
                fromBranch.code(),
                toBranch.code(),
                source.quantity(),
                source.status().name(),
                source.createdAt(),
                source.dispatchedAt(),
                source.completedAt(),
                source.cancelledAt()
        );
    }

    static StockAdjustmentDetail adjustment(
            ReadStockAdjustmentPort.StockAdjustmentSource source,
            BranchRef branch,
            StaffRef actor
    ) {
        return new StockAdjustmentDetail(
                source.code(),
                source.productSku(),
                source.productName(),
                branch.code(),
                branch.name(),
                source.batchNo(),
                source.quantityDelta(),
                source.reason(),
                actor == null ? null : actor.employeeCode(),
                source.createdAt()
        );
    }

    private static PurchaseOrderItemDetail purchaseOrderItem(
            ReadPurchaseOrderPort.PurchaseOrderItemSource source
    ) {
        return new PurchaseOrderItemDetail(
                source.productSku(),
                source.productName(),
                source.trackBatch(),
                source.quantity(),
                source.unitCost(),
                source.lineAmount()
        );
    }
}
