SELECT
    customer_order.order_code,
    customer_order.order_type,
    customer_order.member_id,
    customer_order.branch_id,
    order_item.ref_id AS item_reference_id,
    customer_order.contract_id,
    customer_order.status,
    customer_order.total_amount,
    customer_order.currency,
    customer_order.created_at,
    count(*) OVER() AS total_count
FROM payment.customer_order
JOIN payment.customer_order_item order_item
  ON order_item.order_id = customer_order.id
 AND (
     (customer_order.order_type = 'PACKAGE' AND order_item.item_type = 'PACKAGE')
     OR (customer_order.order_type = 'CLASS_PASS' AND order_item.item_type = 'SESSION')
     OR (customer_order.order_type = 'PT_SESSION' AND order_item.item_type = 'SESSION')
     OR (customer_order.order_type = 'PRIVATE_ROOM' AND order_item.item_type = 'SESSION')
     OR (customer_order.order_type = 'MASSAGE' AND order_item.item_type = 'SESSION')
 )
WHERE customer_order.order_type IN (
    'PACKAGE', 'CLASS_PASS', 'PT_SESSION', 'PRIVATE_ROOM', 'MASSAGE'
)
  AND customer_order.branch_id = :branchId
  AND (:memberId IS NULL OR customer_order.member_id = :memberId)
  AND (:status IS NULL OR customer_order.status = :status)
  AND customer_order.member_id IS NOT NULL
  AND (
      (customer_order.order_type = 'PACKAGE' AND customer_order.contract_id IS NOT NULL)
      OR (customer_order.order_type IN (
              'CLASS_PASS', 'PT_SESSION', 'PRIVATE_ROOM', 'MASSAGE'
          )
          AND customer_order.contract_id IS NULL)
  )
  AND order_item.ref_id IS NOT NULL
ORDER BY customer_order.created_at DESC, customer_order.id DESC
LIMIT :size OFFSET :offset
