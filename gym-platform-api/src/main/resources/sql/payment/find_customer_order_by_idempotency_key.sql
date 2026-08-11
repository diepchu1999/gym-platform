SELECT
    id,
    order_code,
    member_id,
    branch_id,
    order_type,
    contract_id,
    coupon_id,
    status,
    subtotal_amount,
    discount_amount,
    total_amount,
    currency,
    idempotency_key,
    request_fingerprint,
    created_at,
    updated_at
FROM payment.customer_order
WHERE idempotency_key = :idempotencyKey
