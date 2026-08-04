INSERT INTO payment.customer_order (
    member_id,
    branch_id,
    order_type,
    contract_id,
    coupon_id,
    status,
    total_amount,
    currency,
    idempotency_key,
    request_fingerprint
)
VALUES (
    :memberId,
    :branchId,
    :orderType,
    NULL,
    NULL,
    'DRAFT',
    0,
    :currency,
    :idempotencyKey,
    :requestFingerprint
)
ON CONFLICT (idempotency_key)
    WHERE idempotency_key IS NOT NULL
    DO NOTHING
RETURNING id, order_code
