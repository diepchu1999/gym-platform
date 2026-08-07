SELECT payment.id,
       payment.payment_code,
       payment.order_id,
       payment.payment_method,
       payment.payment_status,
       payment.provider,
       payment.provider_transaction_id,
       payment.idempotency_key,
       payment.amount,
       payment.currency,
       payment.paid_at,
       payment.created_at,
       payment.updated_at,
       customer_order.order_code,
       customer_order.order_type,
       customer_order.branch_id,
       customer_order.contract_id,
       count(*) OVER() AS total_count
FROM payment.payment payment
JOIN payment.customer_order customer_order ON customer_order.id = payment.order_id
WHERE customer_order.branch_id = :branchId
  AND (:status IS NULL OR payment.payment_status = :status)
  AND (:paymentMethod IS NULL OR payment.payment_method = :paymentMethod)
ORDER BY payment.created_at DESC, payment.id DESC
LIMIT :size OFFSET :offset
