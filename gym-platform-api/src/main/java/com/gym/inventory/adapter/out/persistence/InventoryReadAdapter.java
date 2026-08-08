package com.gym.inventory.adapter.out.persistence;

import com.gym.inventory.application.port.out.ReadInventoryConstraintContextPort;
import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.ReadPurchaseOrderPort;
import com.gym.inventory.application.port.out.ReadStockAdjustmentPort;
import com.gym.inventory.application.port.out.ReadStockTransferPort;
import com.gym.inventory.domain.FefoBatchAllocator;
import com.gym.inventory.domain.PurchaseOrderStatus;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

@Repository
class InventoryReadAdapter implements ReadProductPartnerPort,
        ReadProductPort,
        ReadPurchaseOrderPort,
        ReadInventoryStockPort,
        ReadProductBatchPort,
        ReadStockTransferPort,
        ReadStockAdjustmentPort,
        ReadInventoryConstraintContextPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    InventoryReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<ProductPartnerSource> findPartnerByCode(String code) {
        return optional(
                InventorySqlPaths.FIND_PARTNER_BY_CODE,
                new MapSqlParameterSource("code", code),
                InventoryRowMappers.PARTNER
        );
    }

    @Override
    public PageResponse<ProductPartnerSource> search(
            ReadProductPartnerPort.SearchCriteria criteria
    ) {
        List<PageRow<ProductPartnerSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_PARTNERS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue(
                                "type",
                                criteria.type() == null ? null : criteria.type().name(),
                                Types.VARCHAR
                        )
                        .addValue("active", criteria.active(), Types.BOOLEAN),
                pageMapper(InventoryRowMappers.PARTNER)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<ProductSource> findBySku(String sku) {
        return optional(
                InventorySqlPaths.FIND_PRODUCT_BY_SKU,
                new MapSqlParameterSource("sku", sku),
                InventoryRowMappers.PRODUCT
        );
    }

    @Override
    public Optional<ProductContext> findProductContext(long productId) {
        return optional(
                InventorySqlPaths.FIND_INVENTORY_CONSTRAINT_PRODUCT,
                new MapSqlParameterSource("productId", productId),
                (rs, rowNum) -> new ProductContext(Rows.string(rs, "sku"))
        );
    }

    @Override
    public List<ProductSource> findBySkus(Collection<String> skus) {
        if (skus.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(InventorySqlPaths.FIND_PRODUCTS_BY_SKUS),
                new MapSqlParameterSource("skus", skus),
                InventoryRowMappers.PRODUCT
        );
    }

    @Override
    public List<ProductSource> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.query(
                sql.load(InventorySqlPaths.FIND_PRODUCTS_BY_IDS),
                new MapSqlParameterSource("ids", ids),
                InventoryRowMappers.PRODUCT
        );
    }

    @Override
    public PageResponse<ProductSource> search(ReadProductPort.SearchCriteria criteria) {
        List<PageRow<ProductSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_PRODUCTS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue(
                                "productType",
                                criteria.productType() == null
                                        ? null
                                        : criteria.productType().name(),
                                Types.VARCHAR
                        )
                        .addValue("active", criteria.active(), Types.BOOLEAN)
                        .addValue("trackBatch", criteria.trackBatch(), Types.BOOLEAN),
                pageMapper(InventoryRowMappers.PRODUCT)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<PurchaseOrderSource> findPurchaseOrderByCode(String code) {
        return optional(
                InventorySqlPaths.FIND_PURCHASE_ORDER_BY_CODE,
                new MapSqlParameterSource("code", code),
                InventoryRowMappers.PURCHASE_ORDER
        );
    }

    @Override
    public List<PurchaseOrderItemSource> listItems(long purchaseOrderId) {
        return jdbc.query(
                sql.load(InventorySqlPaths.LIST_PURCHASE_ORDER_ITEMS),
                new MapSqlParameterSource("purchaseOrderId", purchaseOrderId),
                InventoryRowMappers.PURCHASE_ORDER_ITEM
        );
    }

    @Override
    public PageResponse<PurchaseOrderListSource> search(
            ReadPurchaseOrderPort.SearchCriteria criteria
    ) {
        RowMapper<PurchaseOrderListSource> mapper = (rs, rowNum) ->
                new PurchaseOrderListSource(
                        Rows.string(rs, "po_code"),
                        Rows.string(rs, "partner_code"),
                        Rows.string(rs, "partner_name"),
                        Rows.longValue(rs, "branch_id"),
                        PurchaseOrderStatus.valueOf(Rows.string(rs, "status")),
                        Rows.intValue(rs, "item_count"),
                        Rows.bigDecimal(rs, "total_amount"),
                        Rows.dateTime(rs, "created_at"),
                        Rows.dateTime(rs, "updated_at")
                );
        List<PageRow<PurchaseOrderListSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_PURCHASE_ORDERS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null
                                        ? null
                                        : criteria.status().name(),
                                Types.VARCHAR
                        )
                        .addValue("partnerCode", criteria.partnerCode(), Types.VARCHAR),
                pageMapper(mapper)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public PageResponse<InventoryStockSource> searchStock(
            StockSearchCriteria criteria
    ) {
        List<PageRow<InventoryStockSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_INVENTORY_STOCK),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue(
                                "productType",
                                criteria.productType() == null
                                        ? null
                                        : criteria.productType().name(),
                                Types.VARCHAR
                        )
                        .addValue("lowStock", criteria.lowStock(), Types.BOOLEAN),
                pageMapper(InventoryRowMappers.STOCK)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public PageResponse<StockMovementSource> searchMovements(
            MovementSearchCriteria criteria
    ) {
        List<PageRow<StockMovementSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_STOCK_MOVEMENTS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("productSku", criteria.productSku(), Types.VARCHAR)
                        .addValue(
                                "movementType",
                                criteria.movementType() == null
                                        ? null
                                        : criteria.movementType().name(),
                                Types.VARCHAR
                        ),
                pageMapper(InventoryRowMappers.MOVEMENT)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public OptionalInt findSaleableQuantity(
            long productId,
            long branchId,
            boolean trackBatch,
            java.time.LocalDate transactionDate
    ) {
        List<Integer> quantities = jdbc.query(
                sql.load(InventorySqlPaths.FIND_SALEABLE_QUANTITY),
                new MapSqlParameterSource()
                        .addValue("productId", productId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("trackBatch", trackBatch, Types.BOOLEAN)
                        .addValue("transactionDate", transactionDate, Types.DATE),
                (rs, rowNum) -> Rows.intValue(rs, "saleable_quantity")
        );
        return quantities.isEmpty()
                ? OptionalInt.empty()
                : OptionalInt.of(quantities.getFirst());
    }

    @Override
    public Optional<ProductBatchSource> findByNaturalKey(
            long productId,
            long branchId,
            String batchNo
    ) {
        return optional(
                InventorySqlPaths.FIND_PRODUCT_BATCH,
                new MapSqlParameterSource()
                        .addValue("productId", productId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("batchNo", batchNo, Types.VARCHAR),
                InventoryRowMappers.PRODUCT_BATCH
        );
    }

    @Override
    public List<FefoBatchAllocator.AvailableBatch> lockIssuableFefo(
            long productId,
            long branchId,
            java.time.LocalDate transactionDate
    ) {
        return jdbc.query(
                sql.load(InventorySqlPaths.LOCK_ISSUABLE_BATCHES_FEFO),
                new MapSqlParameterSource()
                        .addValue("productId", productId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("transactionDate", transactionDate, Types.DATE),
                (rs, rowNum) -> new FefoBatchAllocator.AvailableBatch(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "batch_no"),
                        Rows.localDate(rs, "expiry_date"),
                        Rows.intValue(rs, "quantity")
                )
        );
    }

    @Override
    public PageResponse<ProductBatchSource> search(
            ReadProductBatchPort.SearchCriteria criteria
    ) {
        List<PageRow<ProductBatchSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_PRODUCT_BATCHES),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("productSku", criteria.productSku(), Types.VARCHAR)
                        .addValue("expired", criteria.expired(), Types.BOOLEAN)
                        .addValue(
                                "transactionDate",
                                criteria.transactionDate(),
                                Types.DATE
                        ),
                pageMapper(InventoryRowMappers.PRODUCT_BATCH)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<StockTransferSource> findTransferByCode(String code) {
        return optional(
                InventorySqlPaths.FIND_STOCK_TRANSFER_BY_CODE,
                new MapSqlParameterSource("code", code),
                InventoryRowMappers.STOCK_TRANSFER
        );
    }

    @Override
    public Optional<TransferContext> findTransferContext(long transferId) {
        return optional(
                InventorySqlPaths.FIND_INVENTORY_CONSTRAINT_TRANSFER,
                new MapSqlParameterSource("transferId", transferId),
                (rs, rowNum) -> new TransferContext(
                        Rows.string(rs, "code"),
                        Rows.string(rs, "product_sku"),
                        Rows.longValue(rs, "from_branch_id"),
                        Rows.longValue(rs, "to_branch_id")
                )
        );
    }

    @Override
    public List<StockTransferBatchSource> listBatches(long transferId) {
        return jdbc.query(
                sql.load(InventorySqlPaths.LIST_STOCK_TRANSFER_BATCHES),
                new MapSqlParameterSource("transferId", transferId),
                (rs, rowNum) -> new StockTransferBatchSource(
                        Rows.longValue(rs, "source_batch_id"),
                        Rows.string(rs, "batch_no"),
                        Rows.localDate(rs, "expiry_date"),
                        Rows.intValue(rs, "quantity")
                )
        );
    }

    @Override
    public PageResponse<StockTransferSource> search(
            ReadStockTransferPort.SearchCriteria criteria
    ) {
        List<PageRow<StockTransferSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_STOCK_TRANSFERS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("productSku", criteria.productSku(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null
                                        ? null
                                        : criteria.status().name(),
                                Types.VARCHAR
                        ),
                pageMapper(InventoryRowMappers.STOCK_TRANSFER)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<StockAdjustmentSource> findAdjustmentByCode(String code) {
        return optional(
                InventorySqlPaths.FIND_STOCK_ADJUSTMENT_BY_CODE,
                new MapSqlParameterSource("code", code),
                InventoryRowMappers.STOCK_ADJUSTMENT
        );
    }

    @Override
    public PageResponse<StockAdjustmentSource> search(
            ReadStockAdjustmentPort.SearchCriteria criteria
    ) {
        List<PageRow<StockAdjustmentSource>> rows = jdbc.query(
                sql.load(InventorySqlPaths.SEARCH_STOCK_ADJUSTMENTS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("productSku", criteria.productSku(), Types.VARCHAR),
                pageMapper(InventoryRowMappers.STOCK_ADJUSTMENT)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    private <T> Optional<T> optional(
            String path,
            MapSqlParameterSource parameters,
            RowMapper<T> mapper
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    parameters,
                    mapper
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private static MapSqlParameterSource pageParameters(int pageIndex, int size) {
        return new MapSqlParameterSource()
                .addValue("size", size, Types.INTEGER)
                .addValue("offset", (long) pageIndex * size, Types.BIGINT);
    }

    private static <T> RowMapper<PageRow<T>> pageMapper(RowMapper<T> mapper) {
        return (rs, rowNum) -> new PageRow<>(
                mapper.mapRow(rs, rowNum),
                Rows.longValue(rs, "total_count")
        );
    }

    private static <T> PageResponse<T> page(
            List<PageRow<T>> rows,
            int pageIndex,
            int size
    ) {
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::value).toList(),
                total,
                pageIndex,
                size
        );
    }

    private record PageRow<T>(T value, long total) {
    }
}
