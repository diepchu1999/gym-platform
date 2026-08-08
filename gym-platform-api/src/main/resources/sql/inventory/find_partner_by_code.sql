SELECT id,
       code,
       name,
       type,
       contact,
       active,
       created_at,
       updated_at
FROM inventory.product_partner
WHERE code = :code
