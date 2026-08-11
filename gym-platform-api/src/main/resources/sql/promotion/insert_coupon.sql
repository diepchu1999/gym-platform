INSERT INTO promotion.coupon (
    code, name, discount_type, discount_value, applies_to,
    is_student_discount, valid_from, valid_to, usage_limit,
    per_member_limit, status
)
VALUES (
    :code, :name, :discountType, :discountValue, :appliesTo,
    :studentDiscount, :validFrom, :validTo, :usageLimit,
    :perMemberLimit, 'ACTIVE'
)
RETURNING id, code
