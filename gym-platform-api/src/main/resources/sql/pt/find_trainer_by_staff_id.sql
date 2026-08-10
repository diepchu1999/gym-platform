SELECT trainer.id,
       trainer.code,
       trainer.staff_id,
       trainer.branch_id,
       trainer.trainer_tier_id,
       tier.code AS trainer_tier_code,
       tier.name AS trainer_tier_name,
       trainer.specialties,
       trainer.price_per_session,
       trainer.currency,
       trainer.status,
       trainer.created_at,
       trainer.updated_at
FROM pt.trainer_profile trainer
JOIN pt.trainer_tier tier ON tier.id = trainer.trainer_tier_id
WHERE trainer.staff_id = :staffId
