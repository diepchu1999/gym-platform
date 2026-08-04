UPDATE payment.payment
SET payment_status = 'EXPIRED',
    provider_transaction_id = :providerTransactionId,
    paid_at = NULL
WHERE payment_code = :paymentCode
  AND payment_method = 'ONLINE'
  AND payment_status = 'PENDING_PAYMENT'
  AND provider = :provider
  AND provider_transaction_id IS NULL
