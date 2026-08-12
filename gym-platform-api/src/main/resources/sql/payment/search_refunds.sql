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
       refund.created_at,
       count(*) OVER() AS total_count
FROM payment.refund refund
JOIN payment.customer_order customer_order ON customer_order.id = refund.order_id
WHERE refund.branch_id = :branchId
  AND refund.source_interruption_code IS NOT NULL
  AND (:status IS NULL OR refund.status = :status)
ORDER BY refund.created_at DESC, refund.id DESC
LIMIT :size OFFSET :offset
