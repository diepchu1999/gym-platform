SELECT purchase_order.po_code,
       partner.code AS partner_code,
       partner.name AS partner_name,
       purchase_order.branch_id,
       purchase_order.status,
       count(item.id)::int AS item_count,
       purchase_order.total_amount,
       purchase_order.created_at,
       purchase_order.updated_at,
       count(*) OVER () AS total_count
FROM inventory.purchase_order purchase_order
JOIN inventory.product_partner partner ON partner.id = purchase_order.partner_id
LEFT JOIN inventory.purchase_order_item item
       ON item.purchase_order_id = purchase_order.id
WHERE purchase_order.branch_id = :branchId
  AND (:keyword = ''
       OR purchase_order.po_code ILIKE '%' || :keyword || '%'
       OR partner.name ILIKE '%' || :keyword || '%')
  AND (:status IS NULL OR purchase_order.status = :status)
  AND (:partnerCode IS NULL OR partner.code = :partnerCode)
GROUP BY purchase_order.id, partner.id
ORDER BY purchase_order.created_at DESC, purchase_order.id DESC
LIMIT :size OFFSET :offset
