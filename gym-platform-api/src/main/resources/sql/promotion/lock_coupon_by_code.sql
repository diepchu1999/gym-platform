SELECT id, code, name, discount_type, discount_value, applies_to,
       is_student_discount, valid_from, valid_to, usage_limit, used_count,
       per_member_limit, status, created_at, updated_at
FROM promotion.coupon
WHERE upper(code) = upper(:code)
FOR UPDATE
