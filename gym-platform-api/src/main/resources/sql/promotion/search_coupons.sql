SELECT id, code, name, discount_type, discount_value, applies_to,
       is_student_discount, valid_from, valid_to, usage_limit, used_count,
       per_member_limit, status, created_at, updated_at,
       count(*) OVER() AS total_count
FROM promotion.coupon
WHERE (:status IS NULL OR status = :status)
  AND (:appliesTo IS NULL OR applies_to = :appliesTo)
  AND (
      :keyword IS NULL
      OR code ILIKE '%' || :keyword || '%'
      OR name ILIKE '%' || :keyword || '%'
  )
ORDER BY created_at DESC, id DESC
LIMIT :limit OFFSET :offset
