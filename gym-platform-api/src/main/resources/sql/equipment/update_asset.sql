UPDATE equipment.equipment_asset
SET name = :name,
    category = :category,
    room_id = :roomId,
    area = :area,
    purchase_date = :purchaseDate,
    supplier = :supplier,
    next_maintenance_date = :nextMaintenanceDate,
    qr_code = :qrCode
WHERE asset_code = :assetCode
