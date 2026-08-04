UPDATE payment.payment payment
SET payment_status = 'PAID',
    provider_transaction_id = :providerTransactionId,
    paid_at = :paidAt
FROM payment.customer_order customer_order
WHERE payment.payment_code = :paymentCode
  AND payment.payment_method = 'ONLINE'
  AND payment.payment_status = 'PENDING_PAYMENT'
  AND payment.provider = :provider
  AND payment.provider_transaction_id IS NULL
  AND payment.order_id = customer_order.id
  AND payment.amount = customer_order.total_amount
  AND payment.currency = customer_order.currency
