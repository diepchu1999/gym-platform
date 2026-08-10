UPDATE inventory.purchase_order
SET status = 'ORDERED'
WHERE po_code = :code
  AND status = 'DRAFT'
