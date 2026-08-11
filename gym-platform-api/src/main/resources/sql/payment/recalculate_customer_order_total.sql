UPDATE payment.customer_order customer_order
SET subtotal_amount = totals.total_amount,
    discount_amount = 0,
    total_amount = totals.total_amount,
    coupon_id = NULL
FROM (
    SELECT order_id, SUM(line_amount) AS total_amount
    FROM payment.customer_order_item
    WHERE order_id = :orderId
    GROUP BY order_id
) totals
WHERE customer_order.id = :orderId
  AND customer_order.id = totals.order_id
  AND customer_order.status = 'DRAFT'
RETURNING customer_order.total_amount
