INSERT INTO equipment.equipment_asset (
    name,
    category,
    branch_id,
    room_id,
    area,
    purchase_date,
    supplier,
    next_maintenance_date,
    qr_code
)
VALUES (
    :name,
    :category,
    :branchId,
    :roomId,
    :area,
    :purchaseDate,
    :supplier,
    :nextMaintenanceDate,
    :qrCode
)
RETURNING id, asset_code
