UPDATE payment.customer_order customer_order
SET status = 'PENDING_PAYMENT'
WHERE customer_order.order_code = :orderCode
  AND customer_order.status = 'DRAFT'
  AND customer_order.contract_id IS NOT NULL
  AND EXISTS (
      SELECT 1
      FROM payment.customer_order_item
      WHERE order_id = customer_order.id
  )
  AND customer_order.total_amount = (
      SELECT COALESCE(SUM(line_amount), 0)
      FROM payment.customer_order_item
      WHERE order_id = customer_order.id
  )
