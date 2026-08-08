package com.gym.inventory.adapter.out.persistence;

import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadPurchaseOrderPort;
import com.gym.inventory.application.port.out.ReadStockAdjustmentPort;
import com.gym.inventory.application.port.out.ReadStockTransferPort;
import com.gym.inventory.domain.ProductPartnerType;
import com.gym.inventory.domain.ProductType;
import com.gym.inventory.domain.PurchaseOrderStatus;
import com.gym.inventory.domain.StockMovementType;
import com.gym.inventory.domain.StockTransferStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class InventoryRowMappers {
    static final RowMapper<ReadProductPartnerPort.ProductPartnerSource> PARTNER =
            (rs, rowNum) -> new ReadProductPartnerPort.ProductPartnerSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.string(rs, "name"),
                    ProductPartnerType.valueOf(Rows.string(rs, "type")),
                    Rows.string(rs, "contact"),
                    Rows.bool(rs, "active"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadProductPort.ProductSource> PRODUCT =
            (rs, rowNum) -> new ReadProductPort.ProductSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "sku"),
                    Rows.string(rs, "name"),
                    Rows.string(rs, "category"),
                    ProductType.valueOf(Rows.string(rs, "product_type")),
                    Rows.longOrNull(rs, "partner_id"),
                    Rows.string(rs, "partner_code"),
                    Rows.string(rs, "partner_name"),
                    Rows.bigDecimal(rs, "price"),
                    Rows.string(rs, "currency"),
                    Rows.bool(rs, "track_batch"),
                    Rows.bool(rs, "active"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadPurchaseOrderPort.PurchaseOrderSource> PURCHASE_ORDER =
            (rs, rowNum) -> new ReadPurchaseOrderPort.PurchaseOrderSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "po_code"),
                    Rows.longValue(rs, "partner_id"),
                    Rows.string(rs, "partner_code"),
                    Rows.string(rs, "partner_name"),
                    Rows.longValue(rs, "branch_id"),
                    PurchaseOrderStatus.valueOf(Rows.string(rs, "status")),
                    Rows.bigDecimal(rs, "total_amount"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadPurchaseOrderPort.PurchaseOrderItemSource> PURCHASE_ORDER_ITEM =
            (rs, rowNum) -> new ReadPurchaseOrderPort.PurchaseOrderItemSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "purchase_order_id"),
                    Rows.longValue(rs, "product_id"),
                    Rows.string(rs, "product_sku"),
                    Rows.string(rs, "product_name"),
                    Rows.bool(rs, "track_batch"),
                    Rows.intValue(rs, "quantity"),
                    Rows.bigDecimal(rs, "unit_cost"),
                    Rows.bigDecimal(rs, "line_amount")
            );

    static final RowMapper<ReadProductBatchPort.ProductBatchSource> PRODUCT_BATCH =
            (rs, rowNum) -> new ReadProductBatchPort.ProductBatchSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "product_id"),
                    Rows.string(rs, "product_sku"),
                    Rows.string(rs, "product_name"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.string(rs, "batch_no"),
                    Rows.localDate(rs, "expiry_date"),
                    Rows.intValue(rs, "quantity"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadStockTransferPort.StockTransferSource> STOCK_TRANSFER =
            (rs, rowNum) -> new ReadStockTransferPort.StockTransferSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "product_id"),
                    Rows.string(rs, "product_sku"),
                    Rows.string(rs, "product_name"),
                    Rows.bool(rs, "track_batch"),
                    Rows.longValue(rs, "from_branch_id"),
                    Rows.longValue(rs, "to_branch_id"),
                    Rows.intValue(rs, "quantity"),
                    StockTransferStatus.valueOf(Rows.string(rs, "status")),
                    Rows.longValue(rs, "created_by"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "dispatched_at"),
                    Rows.dateTime(rs, "completed_at"),
                    Rows.dateTime(rs, "cancelled_at")
            );

    static final RowMapper<ReadStockAdjustmentPort.StockAdjustmentSource> STOCK_ADJUSTMENT =
            (rs, rowNum) -> new ReadStockAdjustmentPort.StockAdjustmentSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "code"),
                    Rows.longValue(rs, "product_id"),
                    Rows.string(rs, "product_sku"),
                    Rows.string(rs, "product_name"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.string(rs, "batch_no"),
                    Rows.intValue(rs, "quantity_delta"),
                    Rows.string(rs, "reason"),
                    Rows.longValue(rs, "created_by"),
                    Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadInventoryStockPort.InventoryStockSource> STOCK =
            (rs, rowNum) -> new ReadInventoryStockPort.InventoryStockSource(
                    Rows.string(rs, "product_sku"),
                    Rows.string(rs, "product_name"),
                    ProductType.valueOf(Rows.string(rs, "product_type")),
                    Rows.longValue(rs, "branch_id"),
                    Rows.intValue(rs, "quantity"),
                    Rows.intValue(rs, "low_stock_threshold"),
                    Rows.bool(rs, "track_batch"),
                    Rows.bool(rs, "product_active"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadInventoryStockPort.StockMovementSource> MOVEMENT =
            (rs, rowNum) -> new ReadInventoryStockPort.StockMovementSource(
                    Rows.string(rs, "product_sku"),
                    Rows.string(rs, "product_name"),
                    Rows.longValue(rs, "branch_id"),
                    StockMovementType.valueOf(Rows.string(rs, "movement_type")),
                    Rows.intValue(rs, "quantity"),
                    Rows.string(rs, "reference_type"),
                    Rows.string(rs, "reference_code"),
                    Rows.longOrNull(rs, "created_by"),
                    Rows.dateTime(rs, "created_at")
            );

    private InventoryRowMappers() {
    }
}
