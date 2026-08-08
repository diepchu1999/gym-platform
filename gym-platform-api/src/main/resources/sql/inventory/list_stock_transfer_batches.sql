SELECT detail.source_batch_id,
       detail.batch_no,
       detail.expiry_date,
       detail.quantity
FROM inventory.stock_transfer_batch detail
WHERE detail.stock_transfer_id = :transferId
ORDER BY detail.expiry_date ASC NULLS LAST, detail.source_batch_id ASC
