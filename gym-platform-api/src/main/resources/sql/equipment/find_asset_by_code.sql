SELECT id,
       asset_code,
       name,
       category,
       branch_id,
       room_id,
       area,
       status,
       purchase_date,
       supplier,
       next_maintenance_date,
       qr_code,
       created_at,
       updated_at
FROM equipment.equipment_asset
WHERE asset_code = :assetCode
