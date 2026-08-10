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
       product.updated_at,
       count(*) OVER () AS total_count
FROM inventory.product product
LEFT JOIN inventory.product_partner partner ON partner.id = product.partner_id
WHERE (:keyword = ''
       OR product.sku ILIKE '%' || :keyword || '%'
       OR product.name ILIKE '%' || :keyword || '%')
  AND (:productType IS NULL OR product.product_type = :productType)
  AND (:active IS NULL OR product.active = :active)
  AND (:trackBatch IS NULL OR product.track_batch = :trackBatch)
ORDER BY product.sku
LIMIT :size OFFSET :offset
