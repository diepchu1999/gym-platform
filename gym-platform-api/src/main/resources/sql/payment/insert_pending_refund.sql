INSERT INTO payment.refund(
    order_id,
    branch_id,
    source_interruption_code,
    approved_by_staff_id,
    amount,
    reason,
    status
)
VALUES (
    :orderId,
    :branchId,
    :interruptionCode,
    :approvedByStaffId,
    :amount,
    :reason,
    'PENDING'
)
ON CONFLICT (source_interruption_code) WHERE source_interruption_code IS NOT NULL
DO NOTHING
RETURNING id, refund_code
