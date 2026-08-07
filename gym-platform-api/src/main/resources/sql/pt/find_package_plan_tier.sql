SELECT mapping.package_plan_id,
       mapping.trainer_tier_id,
       tier.code AS trainer_tier_code,
       tier.name AS trainer_tier_name,
       mapping.created_at,
       mapping.updated_at
FROM pt.package_plan_tier mapping
JOIN pt.trainer_tier tier ON tier.id = mapping.trainer_tier_id
WHERE mapping.package_plan_id = :packagePlanId
