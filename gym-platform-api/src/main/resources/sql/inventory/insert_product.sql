INSERT INTO inventory.product(
    name,
    category,
    product_type,
    partner_id,
    price,
    currency,
    track_batch
)
VALUES (
    :name,
    :category,
    :productType,
    :partnerId,
    :price,
    :currency,
    :trackBatch
)
RETURNING id, sku
