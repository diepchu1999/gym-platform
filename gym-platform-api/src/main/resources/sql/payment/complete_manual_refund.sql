WITH completed AS (
    UPDATE payment.refund
    SET status = 'COMPLETED',
        completed_by_staff_id = :completedByStaffId,
        completion_note = :completionNote,
        refunded_at = :completedAt
    WHERE refund_code = :refundCode
      AND status = 'PENDING'
      AND approved_by_staff_id <> :completedByStaffId
    RETURNING id, order_id
), affected_payments AS (
    SELECT allocation.payment_id
    FROM payment.refund_allocation allocation
    JOIN completed ON completed.id = allocation.refund_id
), payment_totals AS (
    SELECT payment.id,
           payment.amount,
           COALESCE(sum(allocation.amount) FILTER (
               WHERE refund.status = 'COMPLETED'
                  OR refund.id IN (SELECT id FROM completed)
           ), 0) AS refunded_amount
    FROM payment.payment payment
    JOIN affected_payments affected ON affected.payment_id = payment.id
    LEFT JOIN payment.refund_allocation allocation ON allocation.payment_id = payment.id
    LEFT JOIN payment.refund refund ON refund.id = allocation.refund_id
    GROUP BY payment.id, payment.amount
), updated_payments AS (
    UPDATE payment.payment payment
    SET payment_status = CASE
        WHEN totals.refunded_amount >= totals.amount THEN 'REFUNDED'
        ELSE 'PARTIALLY_REFUNDED'
    END
    FROM payment_totals totals
    WHERE payment.id = totals.id
    RETURNING payment.id
), order_total AS (
    SELECT customer_order.id,
           customer_order.total_amount,
           COALESCE(sum(refund.amount) FILTER (
               WHERE refund.status = 'COMPLETED'
                  OR refund.id IN (SELECT id FROM completed)
           ), 0) AS refunded_amount
    FROM payment.customer_order customer_order
    JOIN completed ON completed.order_id = customer_order.id
    LEFT JOIN payment.refund refund ON refund.order_id = customer_order.id
    GROUP BY customer_order.id, customer_order.total_amount
), updated_order AS (
    UPDATE payment.customer_order customer_order
    SET status = CASE
        WHEN total.refunded_amount >= total.total_amount THEN 'REFUNDED'
        ELSE 'PARTIALLY_REFUNDED'
    END
    FROM order_total total
    WHERE customer_order.id = total.id
    RETURNING customer_order.id
)
SELECT (SELECT count(*) FROM completed)::int AS completed_refunds,
       (SELECT count(*) FROM updated_payments)::int AS updated_payments,
       (SELECT count(*) FROM updated_order)::int AS updated_orders
