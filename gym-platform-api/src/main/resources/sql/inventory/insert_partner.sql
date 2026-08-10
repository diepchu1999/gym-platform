INSERT INTO inventory.product_partner(name, type, contact)
VALUES (:name, :type, :contact)
RETURNING id, code
