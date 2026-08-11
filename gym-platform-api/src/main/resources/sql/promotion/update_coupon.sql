UPDATE promotion.coupon
SET name = :name,
    discount_type = :discountType,
    discount_value = :discountValue,
    applies_to = :appliesTo,
    is_student_discount = :studentDiscount,
    valid_from = :validFrom,
    valid_to = :validTo,
    usage_limit = :usageLimit,
    per_member_limit = :perMemberLimit
WHERE id = :id
  AND status <> 'EXPIRED'
