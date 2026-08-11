INSERT INTO promotion.coupon_redemption (
    coupon_id, member_id, order_id, status, reserved_at, expires_at,
    subtotal_amount, discount_amount, total_amount, currency, order_type,
    student_eligibility_verified
)
SELECT
    coupon.id, :memberId, :orderId, 'RESERVED', :reservedAt, :expiresAt,
    :subtotalAmount, :discountAmount, :totalAmount, :currency, :orderType,
    :studentEligibilityVerified
FROM promotion.coupon coupon
WHERE coupon.id = :couponId
  AND coupon.status = 'ACTIVE'
  AND (coupon.valid_from IS NULL OR coupon.valid_from <= :reservedAt)
  AND (coupon.valid_to IS NULL OR coupon.valid_to > :reservedAt)
  AND (
      coupon.usage_limit IS NULL
      OR coupon.used_count + (
          SELECT count(*)
          FROM promotion.coupon_redemption active_reservation
          WHERE active_reservation.coupon_id = coupon.id
            AND active_reservation.status = 'RESERVED'
            AND active_reservation.expires_at > :reservedAt
      ) < coupon.usage_limit
  )
  AND (
      SELECT count(*)
      FROM promotion.coupon_redemption member_usage
      WHERE member_usage.coupon_id = coupon.id
        AND member_usage.member_id = :memberId
        AND (
            member_usage.status = 'CONSUMED'
            OR (
                member_usage.status = 'RESERVED'
                AND member_usage.expires_at > :reservedAt
            )
        )
  ) < coupon.per_member_limit
ON CONFLICT (coupon_id, order_id) DO NOTHING
RETURNING id
