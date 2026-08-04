INSERT INTO finance.installment_application (
    order_id,
    provider,
    status,
    amount
)
VALUES (
    :orderId,
    :provider,
    'DRAFT',
    :amount
)
ON CONFLICT DO NOTHING
RETURNING id, application_code
