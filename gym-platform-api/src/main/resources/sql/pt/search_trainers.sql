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
       trainer.updated_at,
       count(*) OVER () AS total_count
FROM pt.trainer_profile trainer
JOIN pt.trainer_tier tier ON tier.id = trainer.trainer_tier_id
WHERE trainer.branch_id = :branchId
  AND (:status IS NULL OR trainer.status = :status)
  AND (
      :keyword = ''
      OR trainer.code ILIKE '%' || :keyword || '%'
      OR tier.code ILIKE '%' || :keyword || '%'
      OR tier.name ILIKE '%' || :keyword || '%'
      OR coalesce(trainer.specialties, '') ILIKE '%' || :keyword || '%'
  )
ORDER BY trainer.code
LIMIT :size OFFSET :offset
