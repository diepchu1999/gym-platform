UPDATE payment.customer_order customer_order
SET status = 'PENDING_PAYMENT'
WHERE customer_order.order_code = :orderCode
  AND customer_order.order_type = 'PRIVATE_ROOM'
  AND customer_order.status = 'DRAFT'
  AND customer_order.contract_id IS NULL
  AND customer_order.total_amount > 0
  AND customer_order.total_amount = (
      SELECT COALESCE(SUM(line_amount), 0)
      FROM payment.customer_order_item
      WHERE order_id = customer_order.id
  )
  AND 1 = (
      SELECT count(*)
      FROM payment.customer_order_item
      WHERE order_id = customer_order.id
  )
  AND EXISTS (
      SELECT 1
      FROM payment.customer_order_item
      WHERE order_id = customer_order.id
        AND item_type = 'SESSION'
        AND ref_id IS NOT NULL
        AND quantity = 1
  )
