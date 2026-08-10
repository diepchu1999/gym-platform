package com.gym.inventory.adapter.out.persistence;

final class InventorySqlPaths {
    static final String FIND_PARTNER_BY_CODE = "sql/inventory/find_partner_by_code.sql";
    static final String SEARCH_PARTNERS = "sql/inventory/search_partners.sql";
    static final String INSERT_PARTNER = "sql/inventory/insert_partner.sql";
    static final String FIND_PRODUCT_BY_SKU = "sql/inventory/find_product_by_sku.sql";
    static final String FIND_INVENTORY_CONSTRAINT_PRODUCT =
            "sql/inventory/find_inventory_constraint_product.sql";
    static final String FIND_PRODUCTS_BY_SKUS = "sql/inventory/find_products_by_skus.sql";
    static final String FIND_PRODUCTS_BY_IDS = "sql/inventory/find_products_by_ids.sql";
    static final String SEARCH_PRODUCTS = "sql/inventory/search_products.sql";
    static final String INSERT_PRODUCT = "sql/inventory/insert_product.sql";
    static final String FIND_PURCHASE_ORDER_BY_CODE =
            "sql/inventory/find_purchase_order_by_code.sql";
    static final String LIST_PURCHASE_ORDER_ITEMS =
            "sql/inventory/list_purchase_order_items.sql";
    static final String SEARCH_PURCHASE_ORDERS =
            "sql/inventory/search_purchase_orders.sql";
    static final String INSERT_PURCHASE_ORDER =
            "sql/inventory/insert_purchase_order.sql";
    static final String INSERT_PURCHASE_ORDER_ITEM =
            "sql/inventory/insert_purchase_order_item.sql";
    static final String MARK_PURCHASE_ORDER_ORDERED =
            "sql/inventory/mark_purchase_order_ordered.sql";
    static final String CLAIM_PURCHASE_ORDER_RECEIPT =
            "sql/inventory/claim_purchase_order_receipt.sql";
    static final String RECEIVE_PURCHASE_ORDER_ITEM =
            "sql/inventory/receive_purchase_order_item.sql";
    static final String RECEIVE_PURCHASE_ORDER_BATCH =
            "sql/inventory/receive_purchase_order_batch.sql";
    static final String SEARCH_INVENTORY_STOCK =
            "sql/inventory/search_inventory_stock.sql";
    static final String SEARCH_STOCK_MOVEMENTS =
            "sql/inventory/search_stock_movements.sql";
    static final String FIND_SALEABLE_QUANTITY =
            "sql/inventory/find_saleable_quantity.sql";
    static final String FIND_PRODUCT_BATCH =
            "sql/inventory/find_product_batch.sql";
    static final String LOCK_ISSUABLE_BATCHES_FEFO =
            "sql/inventory/lock_issuable_batches_fefo.sql";
    static final String SEARCH_PRODUCT_BATCHES =
            "sql/inventory/search_product_batches.sql";
    static final String INSERT_STOCK_TRANSFER =
            "sql/inventory/insert_stock_transfer.sql";
    static final String FIND_STOCK_TRANSFER_BY_CODE =
            "sql/inventory/find_stock_transfer_by_code.sql";
    static final String FIND_INVENTORY_CONSTRAINT_TRANSFER =
            "sql/inventory/find_inventory_constraint_transfer.sql";
    static final String LIST_STOCK_TRANSFER_BATCHES =
            "sql/inventory/list_stock_transfer_batches.sql";
    static final String SEARCH_STOCK_TRANSFERS =
            "sql/inventory/search_stock_transfers.sql";
    static final String CLAIM_STOCK_TRANSFER_DISPATCH =
            "sql/inventory/claim_stock_transfer_dispatch.sql";
    static final String RECORD_STOCK_TRANSFER_OUT =
            "sql/inventory/record_stock_transfer_out.sql";
    static final String DEDUCT_STOCK_TRANSFER_BATCH =
            "sql/inventory/deduct_stock_transfer_batch.sql";
    static final String DEDUCT_SALE_BATCH =
            "sql/inventory/deduct_sale_batch.sql";
    static final String RECORD_INVENTORY_SALE =
            "sql/inventory/record_inventory_sale.sql";
    static final String CLAIM_STOCK_TRANSFER_COMPLETION =
            "sql/inventory/claim_stock_transfer_completion.sql";
    static final String RECEIVE_STOCK_TRANSFER_BATCH =
            "sql/inventory/receive_stock_transfer_batch.sql";
    static final String RECORD_STOCK_TRANSFER_IN =
            "sql/inventory/record_stock_transfer_in.sql";
    static final String CLAIM_STOCK_TRANSFER_CANCELLATION =
            "sql/inventory/claim_stock_transfer_cancellation.sql";
    static final String RESTORE_STOCK_TRANSFER_BATCH =
            "sql/inventory/restore_stock_transfer_batch.sql";
    static final String RECORD_STOCK_TRANSFER_RETURN =
            "sql/inventory/record_stock_transfer_return.sql";
    static final String ADJUST_PRODUCT_BATCH =
            "sql/inventory/adjust_product_batch.sql";
    static final String RECORD_STOCK_ADJUSTMENT =
            "sql/inventory/record_stock_adjustment.sql";
    static final String FIND_STOCK_ADJUSTMENT_BY_CODE =
            "sql/inventory/find_stock_adjustment_by_code.sql";
    static final String SEARCH_STOCK_ADJUSTMENTS =
            "sql/inventory/search_stock_adjustments.sql";

    private InventorySqlPaths() {
    }
}
