INSERT INTO pt.trainer_profile (
    staff_id,
    branch_id,
    trainer_tier_id,
    specialties,
    price_per_session,
    currency
)
VALUES (
    :staffId,
    :branchId,
    :trainerTierId,
    :specialties,
    :pricePerSession,
    :currency
)
RETURNING id, code
