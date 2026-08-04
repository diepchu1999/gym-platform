UPDATE payment.customer_order customer_order
SET status = 'PAID'
WHERE customer_order.order_code = :orderCode
  AND customer_order.status = 'PENDING_PAYMENT'
  AND EXISTS (
      SELECT 1
      FROM payment.payment payment
      WHERE payment.id = :paymentId
        AND payment.order_id = customer_order.id
        AND payment.payment_status = 'PAID'
        AND payment.amount = customer_order.total_amount
        AND payment.currency = customer_order.currency
  )
