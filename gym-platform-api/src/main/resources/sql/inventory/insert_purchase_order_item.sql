INSERT INTO inventory.purchase_order_item(
    purchase_order_id,
    product_id,
    quantity,
    unit_cost,
    line_amount
)
VALUES (
    :purchaseOrderId,
    :productId,
    :quantity,
    :unitCost,
    :lineAmount
)
