INSERT INTO payment.payment (
    order_id,
    payment_method,
    payment_status,
    provider,
    provider_transaction_id,
    idempotency_key,
    amount,
    currency,
    paid_at
)
VALUES (
    :orderId,
    :paymentMethod,
    'PENDING_PAYMENT',
    :provider,
    NULL,
    :idempotencyKey,
    :amount,
    :currency,
    NULL
)
ON CONFLICT DO NOTHING
RETURNING id, payment_code
