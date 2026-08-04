INSERT INTO payment.customer_order_item (
    order_id,
    item_type,
    ref_id,
    description,
    quantity,
    unit_price,
    line_amount
)
VALUES (
    :orderId,
    :itemType,
    :referenceId,
    :description,
    :quantity,
    :unitPrice,
    :lineAmount
)
