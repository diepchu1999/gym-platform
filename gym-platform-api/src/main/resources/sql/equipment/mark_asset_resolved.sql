UPDATE equipment.equipment_asset
SET status = :target
WHERE asset_code = :assetCode
  AND status = :expected
