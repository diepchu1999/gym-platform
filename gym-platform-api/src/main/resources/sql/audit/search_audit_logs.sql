SELECT actor_type,
       actor_code,
       action,
       entity_type,
       entity_code,
       before_data::text AS before_data,
       after_data::text AS after_data,
       ip_address,
       created_at,
       count(*) OVER () AS total_count
FROM audit.audit_log
WHERE branch_id = :branchId
  AND (:action IS NULL OR action = :action)
  AND (:entityType IS NULL OR entity_type = :entityType)
  AND (:entityCode IS NULL OR entity_code = :entityCode)
  AND (:actorCode IS NULL OR actor_code = :actorCode)
  AND (:from IS NULL OR created_at >= :from)
  AND (:to IS NULL OR created_at <= :to)
ORDER BY created_at DESC, id DESC
LIMIT :size OFFSET :offset
