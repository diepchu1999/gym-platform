INSERT INTO pt.package_plan_tier (package_plan_id, trainer_tier_id)
VALUES (:packagePlanId, :trainerTierId)
ON CONFLICT (package_plan_id) DO UPDATE
SET trainer_tier_id = EXCLUDED.trainer_tier_id
