INSERT INTO inventory.purchase_order(partner_id, branch_id, total_amount)
VALUES (:partnerId, :branchId, :totalAmount)
RETURNING id, po_code
