SELECT
    id,
    order_id,
    item_type,
    ref_id,
    description,
    quantity,
    unit_price,
    line_amount,
    created_at
FROM payment.customer_order_item
WHERE order_id = :orderId
ORDER BY id
