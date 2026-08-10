SELECT product.sku
FROM inventory.product product
WHERE product.id = :productId
