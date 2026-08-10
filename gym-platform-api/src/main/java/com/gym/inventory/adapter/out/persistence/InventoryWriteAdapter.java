package com.gym.inventory.adapter.out.persistence;

import com.gym.inventory.application.port.out.WriteInventoryStockPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.application.port.out.WriteProductPartnerPort;
import com.gym.inventory.application.port.out.WriteProductPort;
import com.gym.inventory.application.port.out.WritePurchaseOrderPort;
import com.gym.inventory.application.port.out.WriteStockAdjustmentPort;
import com.gym.inventory.application.port.out.WriteStockTransferPort;
import com.gym.inventory.domain.StockTransferStatus;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.Optional;

@Repository
class InventoryWriteAdapter implements WriteProductPartnerPort,
        WriteProductPort,
        WritePurchaseOrderPort,
        WriteInventoryStockPort,
        WriteProductBatchPort,
        WriteStockTransferPort,
        WriteStockAdjustmentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    InventoryWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedPartner createPartner(NewPartner partner) {
        InsertedPartner inserted = jdbc.queryForObject(
                sql.load(InventorySqlPaths.INSERT_PARTNER),
                new MapSqlParameterSource()
                        .addValue("name", partner.name(), Types.VARCHAR)
                        .addValue("type", partner.type().name(), Types.VARCHAR)
                        .addValue("contact", partner.contact(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedPartner(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Product partner insert returned no row");
        }
        return inserted;
    }

    @Override
    public InsertedProduct createProduct(NewProduct product) {
        InsertedProduct inserted = jdbc.queryForObject(
                sql.load(InventorySqlPaths.INSERT_PRODUCT),
                new MapSqlParameterSource()
                        .addValue("name", product.name(), Types.VARCHAR)
                        .addValue("category", product.category(), Types.VARCHAR)
                        .addValue("productType", product.productType().name(), Types.VARCHAR)
                        .addValue("partnerId", product.partnerId(), Types.BIGINT)
                        .addValue("price", product.price(), Types.NUMERIC)
                        .addValue("currency", product.currency(), Types.VARCHAR)
                        .addValue("trackBatch", product.trackBatch(), Types.BOOLEAN),
                (rs, rowNum) -> new InsertedProduct(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "sku")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Product insert returned no row");
        }
        return inserted;
    }

    @Override
    public InsertedPurchaseOrder createPurchaseOrder(NewPurchaseOrder purchaseOrder) {
        InsertedPurchaseOrder inserted = jdbc.queryForObject(
                sql.load(InventorySqlPaths.INSERT_PURCHASE_ORDER),
                new MapSqlParameterSource()
                        .addValue("partnerId", purchaseOrder.partnerId(), Types.BIGINT)
                        .addValue("branchId", purchaseOrder.branchId(), Types.BIGINT)
                        .addValue("totalAmount", purchaseOrder.totalAmount(), Types.NUMERIC),
                (rs, rowNum) -> new InsertedPurchaseOrder(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "po_code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Purchase order insert returned no row");
        }
        SqlParameterSource[] items = purchaseOrder.items().stream()
                .map(item -> new MapSqlParameterSource()
                        .addValue("purchaseOrderId", inserted.id(), Types.BIGINT)
                        .addValue("productId", item.productId(), Types.BIGINT)
                        .addValue("quantity", item.quantity(), Types.INTEGER)
                        .addValue("unitCost", item.unitCost(), Types.NUMERIC)
                        .addValue("lineAmount", item.lineAmount(), Types.NUMERIC))
                .toArray(SqlParameterSource[]::new);
        int[] rows = jdbc.batchUpdate(
                sql.load(InventorySqlPaths.INSERT_PURCHASE_ORDER_ITEM),
                items
        );
        for (int rowCount : rows) {
            if (rowCount != 1) {
                throw new IllegalStateException("Purchase order item insert failed");
            }
        }
        return inserted;
    }

    @Override
    public int markOrdered(String code) {
        return jdbc.update(
                sql.load(InventorySqlPaths.MARK_PURCHASE_ORDER_ORDERED),
                new MapSqlParameterSource("code", code)
        );
    }

    @Override
    public int claimReceipt(String code) {
        return jdbc.update(
                sql.load(InventorySqlPaths.CLAIM_PURCHASE_ORDER_RECEIPT),
                new MapSqlParameterSource("code", code)
        );
    }

    @Override
    public ReceivedStock receivePurchaseOrderItem(PurchaseOrderReceipt receipt) {
        ReceivedStock result = jdbc.queryForObject(
                sql.load(InventorySqlPaths.RECEIVE_PURCHASE_ORDER_ITEM),
                new MapSqlParameterSource()
                        .addValue(
                                "purchaseOrderItemId",
                                receipt.purchaseOrderItemId(),
                                Types.BIGINT
                        )
                        .addValue("productId", receipt.productId(), Types.BIGINT)
                        .addValue("branchId", receipt.branchId(), Types.BIGINT)
                        .addValue("quantity", receipt.quantity(), Types.INTEGER)
                        .addValue(
                                "receivedByStaffId",
                                receipt.receivedByStaffId(),
                                Types.BIGINT
                        ),
                (rs, rowNum) -> new ReceivedStock(
                        Rows.intValue(rs, "quantity_after_receipt")
                )
        );
        if (result == null) {
            throw new IllegalStateException(
                    "Purchase order receipt did not update stock and ledger"
            );
        }
        return result;
    }

    @Override
    public Optional<MutatedBatch> receivePurchaseOrderBatch(
            PurchaseOrderBatchReceipt receipt
    ) {
        return mutateBatch(
                InventorySqlPaths.RECEIVE_PURCHASE_ORDER_BATCH,
                new MapSqlParameterSource()
                        .addValue("productId", receipt.productId(), Types.BIGINT)
                        .addValue("branchId", receipt.branchId(), Types.BIGINT)
                        .addValue("batchNo", receipt.batchNo(), Types.VARCHAR)
                        .addValue("expiryDate", receipt.expiryDate(), Types.DATE)
                        .addValue("quantity", receipt.quantity(), Types.INTEGER)
        );
    }

    @Override
    public InsertedTransfer create(NewTransfer transfer) {
        InsertedTransfer inserted = jdbc.queryForObject(
                sql.load(InventorySqlPaths.INSERT_STOCK_TRANSFER),
                new MapSqlParameterSource()
                        .addValue("productId", transfer.productId(), Types.BIGINT)
                        .addValue("fromBranchId", transfer.fromBranchId(), Types.BIGINT)
                        .addValue("toBranchId", transfer.toBranchId(), Types.BIGINT)
                        .addValue("quantity", transfer.quantity(), Types.INTEGER)
                        .addValue("createdBy", transfer.createdBy(), Types.BIGINT),
                (rs, rowNum) -> new InsertedTransfer(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Stock transfer insert returned no row");
        }
        return inserted;
    }

    @Override
    public int claimDispatch(String code) {
        return jdbc.update(
                sql.load(InventorySqlPaths.CLAIM_STOCK_TRANSFER_DISPATCH),
                new MapSqlParameterSource("code", code)
        );
    }

    @Override
    public Optional<ChangedStock> recordTransferOut(TransferStockChange change) {
        return changeStock(InventorySqlPaths.RECORD_STOCK_TRANSFER_OUT, change);
    }

    @Override
    public Optional<MutatedBatch> deductTransferBatch(
            TransferBatchDeduction deduction
    ) {
        return mutateBatch(
                InventorySqlPaths.DEDUCT_STOCK_TRANSFER_BATCH,
                new MapSqlParameterSource()
                        .addValue("transferId", deduction.transferId(), Types.BIGINT)
                        .addValue(
                                "batchId",
                                deduction.allocation().batchId(),
                                Types.BIGINT
                        )
                        .addValue(
                                "batchNo",
                                deduction.allocation().batchNo(),
                                Types.VARCHAR
                        )
                        .addValue(
                                "expiryDate",
                                deduction.allocation().expiryDate(),
                                Types.DATE
                        )
                        .addValue(
                                "quantity",
                                deduction.allocation().quantity(),
                                Types.INTEGER
                        )
        );
    }

    @Override
    public Optional<MutatedBatch> deductSaleBatch(SaleBatchDeduction deduction) {
        return mutateBatch(
                InventorySqlPaths.DEDUCT_SALE_BATCH,
                new MapSqlParameterSource()
                        .addValue(
                                "batchId",
                                deduction.allocation().batchId(),
                                Types.BIGINT
                        )
                        .addValue(
                                "quantity",
                                deduction.allocation().quantity(),
                                Types.INTEGER
                        )
        );
    }

    @Override
    public Optional<SoldStock> recordSale(SaleStockChange sale) {
        return jdbc.query(
                sql.load(InventorySqlPaths.RECORD_INVENTORY_SALE),
                new MapSqlParameterSource()
                        .addValue("orderItemId", sale.orderItemId(), Types.BIGINT)
                        .addValue("orderCode", sale.orderCode(), Types.VARCHAR)
                        .addValue("productId", sale.productId(), Types.BIGINT)
                        .addValue("branchId", sale.branchId(), Types.BIGINT)
                        .addValue("quantity", sale.quantity(), Types.INTEGER)
                        .addValue("soldByStaffId", sale.soldByStaffId(), Types.BIGINT),
                (rs, rowNum) -> new SoldStock(Rows.intValue(rs, "quantity_after"))
        ).stream().findFirst();
    }

    @Override
    public int claimCompletion(String code) {
        return jdbc.update(
                sql.load(InventorySqlPaths.CLAIM_STOCK_TRANSFER_COMPLETION),
                new MapSqlParameterSource("code", code)
        );
    }

    @Override
    public Optional<MutatedBatch> receiveTransferredBatch(
            TransferBatchReceipt receipt
    ) {
        return mutateBatch(
                InventorySqlPaths.RECEIVE_STOCK_TRANSFER_BATCH,
                new MapSqlParameterSource()
                        .addValue("productId", receipt.productId(), Types.BIGINT)
                        .addValue("branchId", receipt.branchId(), Types.BIGINT)
                        .addValue("batchNo", receipt.batchNo(), Types.VARCHAR)
                        .addValue("expiryDate", receipt.expiryDate(), Types.DATE)
                        .addValue("quantity", receipt.quantity(), Types.INTEGER)
        );
    }

    @Override
    public ChangedStock recordTransferIn(TransferStockChange change) {
        return changeStock(InventorySqlPaths.RECORD_STOCK_TRANSFER_IN, change)
                .orElseThrow(() -> new IllegalStateException(
                        "Transfer completion did not update destination stock and ledger"
                ));
    }

    @Override
    public Optional<CancellationClaim> claimCancellation(String code) {
        return jdbc.query(
                sql.load(InventorySqlPaths.CLAIM_STOCK_TRANSFER_CANCELLATION),
                new MapSqlParameterSource("code", code),
                (rs, rowNum) -> new CancellationClaim(
                        Rows.longValue(rs, "id"),
                        StockTransferStatus.valueOf(Rows.string(rs, "previous_status"))
                )
        ).stream().findFirst();
    }

    @Override
    public Optional<MutatedBatch> restoreTransferBatch(
            TransferBatchRestoration restoration
    ) {
        return mutateBatch(
                InventorySqlPaths.RESTORE_STOCK_TRANSFER_BATCH,
                new MapSqlParameterSource()
                        .addValue(
                                "sourceBatchId",
                                restoration.sourceBatchId(),
                                Types.BIGINT
                        )
                        .addValue("quantity", restoration.quantity(), Types.INTEGER)
        );
    }

    @Override
    public ChangedStock recordReturn(TransferStockChange change) {
        return changeStock(InventorySqlPaths.RECORD_STOCK_TRANSFER_RETURN, change)
                .orElseThrow(() -> new IllegalStateException(
                        "Transfer cancellation did not restore source stock and ledger"
                ));
    }

    @Override
    public Optional<MutatedBatch> adjustBatch(BatchAdjustment adjustment) {
        return mutateBatch(
                InventorySqlPaths.ADJUST_PRODUCT_BATCH,
                new MapSqlParameterSource()
                        .addValue("productId", adjustment.productId(), Types.BIGINT)
                        .addValue("branchId", adjustment.branchId(), Types.BIGINT)
                        .addValue("batchNo", adjustment.batchNo(), Types.VARCHAR)
                        .addValue("expiryDate", adjustment.expiryDate(), Types.DATE)
                        .addValue(
                                "quantityDelta",
                                adjustment.quantityDelta(),
                                Types.INTEGER
                        )
        );
    }

    @Override
    public Optional<InsertedAdjustment> recordAdjustment(NewAdjustment adjustment) {
        return jdbc.query(
                sql.load(InventorySqlPaths.RECORD_STOCK_ADJUSTMENT),
                new MapSqlParameterSource()
                        .addValue("productId", adjustment.productId(), Types.BIGINT)
                        .addValue("branchId", adjustment.branchId(), Types.BIGINT)
                        .addValue(
                                "productBatchId",
                                adjustment.productBatchId(),
                                Types.BIGINT
                        )
                        .addValue(
                                "quantityDelta",
                                adjustment.quantityDelta(),
                                Types.INTEGER
                        )
                        .addValue("reason", adjustment.reason(), Types.VARCHAR)
                        .addValue("createdBy", adjustment.createdBy(), Types.BIGINT),
                (rs, rowNum) -> new InsertedAdjustment(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code"),
                        Rows.intValue(rs, "quantity_after")
                )
        ).stream().findFirst();
    }

    private Optional<MutatedBatch> mutateBatch(
            String path,
            MapSqlParameterSource parameters
    ) {
        return jdbc.query(
                sql.load(path),
                parameters,
                (rs, rowNum) -> new MutatedBatch(
                        Rows.longValue(rs, "id"),
                        Rows.intValue(rs, "quantity")
                )
        ).stream().findFirst();
    }

    private Optional<ChangedStock> changeStock(
            String path,
            TransferStockChange change
    ) {
        return jdbc.query(
                sql.load(path),
                new MapSqlParameterSource()
                        .addValue("transferId", change.transferId(), Types.BIGINT)
                        .addValue("productId", change.productId(), Types.BIGINT)
                        .addValue("branchId", change.branchId(), Types.BIGINT)
                        .addValue("quantity", change.quantity(), Types.INTEGER)
                        .addValue("actorStaffId", change.actorStaffId(), Types.BIGINT),
                (rs, rowNum) -> new ChangedStock(
                        Rows.intValue(rs, "quantity_after")
                )
        ).stream().findFirst();
    }
}
