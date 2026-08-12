SELECT refund.id,
       refund.refund_code,
       refund.order_id,
       customer_order.order_code,
       refund.branch_id,
       refund.source_interruption_code,
       refund.amount,
       customer_order.currency,
       refund.reason,
       refund.status,
       refund.approved_by_staff_id,
       refund.completed_by_staff_id,
       refund.completion_note,
       refund.refunded_at,
       refund.created_at
FROM payment.refund refund
JOIN payment.customer_order customer_order ON customer_order.id = refund.order_id
WHERE refund.refund_code = :refundCode
  AND refund.source_interruption_code IS NOT NULL
