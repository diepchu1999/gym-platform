SELECT product.id,
       product.sku,
       product.name,
       product.category,
       product.product_type,
       product.partner_id,
       partner.code AS partner_code,
       partner.name AS partner_name,
       product.price,
       product.currency,
       product.track_batch,
       product.active,
       product.created_at,
       product.updated_at
FROM inventory.product product
LEFT JOIN inventory.product_partner partner ON partner.id = product.partner_id
WHERE product.id IN (:ids)
ORDER BY product.id
