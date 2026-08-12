WITH locked AS MATERIALIZED (
    SELECT payment.id,
           payment.payment_code,
           payment.payment_method,
           payment.amount,
           payment.currency,
           payment.paid_at
    FROM payment.payment payment
    WHERE payment.order_id = :orderId
      AND payment.payment_status IN ('PAID', 'PARTIALLY_REFUNDED')
      AND (
          payment.payment_method <> 'INSTALLMENT'
          OR EXISTS (
              SELECT 1
              FROM finance.installment_application installment
              WHERE installment.order_id = payment.order_id
                AND installment.status = 'DISBURSED'
          )
      )
    ORDER BY payment.paid_at, payment.id
    FOR UPDATE
), allocated AS (
    SELECT allocation.payment_id,
           sum(allocation.amount) AS amount
    FROM payment.refund_allocation allocation
    JOIN payment.refund refund ON refund.id = allocation.refund_id
    WHERE refund.status IN ('PENDING', 'COMPLETED')
      AND allocation.payment_id IN (SELECT id FROM locked)
    GROUP BY allocation.payment_id
)
SELECT locked.id,
       locked.payment_code,
       locked.payment_method,
       locked.amount,
       COALESCE(allocated.amount, 0) AS allocated_amount,
       locked.currency,
       locked.paid_at
FROM locked
LEFT JOIN allocated ON allocated.payment_id = locked.id
ORDER BY locked.paid_at, locked.id
