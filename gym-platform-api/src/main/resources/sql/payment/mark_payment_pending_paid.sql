UPDATE payment.payment
SET payment_status = 'PAID',
    paid_at = :paidAt
WHERE payment_code = :paymentCode
  AND payment_status = 'PENDING_PAYMENT'
  AND paid_at IS NULL
