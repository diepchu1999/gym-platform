UPDATE pt.trainer_profile
SET trainer_tier_id = :trainerTierId,
    specialties = :specialties,
    price_per_session = :pricePerSession,
    currency = :currency,
    status = :status
WHERE id = :id
