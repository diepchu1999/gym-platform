UPDATE payment.customer_order customer_order
SET status = 'PENDING_PAYMENT'
WHERE customer_order.order_code = :orderCode
  AND customer_order.order_type = :orderType
  AND customer_order.order_type IN ('POS_PRODUCT', 'PANTRY')
  AND customer_order.status = 'DRAFT'
  AND customer_order.contract_id IS NULL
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
  AND NOT EXISTS (
      SELECT 1
      FROM payment.customer_order_item item
      WHERE item.order_id = customer_order.id
        AND (
            item.ref_id IS NULL
            OR item.quantity <= 0
            OR item.line_amount <> item.unit_price * item.quantity
            OR (:orderType = 'POS_PRODUCT' AND item.item_type <> 'PRODUCT')
            OR (:orderType = 'PANTRY' AND item.item_type <> 'PANTRY')
        )
  )
