UPDATE inventory.purchase_order
SET status = 'RECEIVED'
WHERE po_code = :code
  AND status = 'ORDERED'
