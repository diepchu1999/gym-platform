SELECT purchase_order.id,
       purchase_order.po_code,
       purchase_order.partner_id,
       partner.code AS partner_code,
       partner.name AS partner_name,
       purchase_order.branch_id,
       purchase_order.status,
       purchase_order.total_amount,
       purchase_order.created_at,
       purchase_order.updated_at
FROM inventory.purchase_order purchase_order
JOIN inventory.product_partner partner ON partner.id = purchase_order.partner_id
WHERE purchase_order.po_code = :code
