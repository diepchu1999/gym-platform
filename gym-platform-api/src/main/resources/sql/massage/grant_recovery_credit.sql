WITH claimed_booking AS (
    UPDATE massage.massage_booking massage_booking
    SET free_quota_restored_at = :grantedAt
    WHERE massage_booking.booking_id = :bookingId
      AND massage_booking.free_quota_used
      AND massage_booking.source_vip_membership_id IS NOT NULL
      AND massage_booking.free_quota_restored_at IS NULL
    RETURNING massage_booking.booking_id,
              massage_booking.source_vip_membership_id,
              massage_booking.source_vip_valid_to
), source_booking AS (
    SELECT claimed.booking_id,
           booking_row.member_id,
           claimed.source_vip_membership_id,
           claimed.source_vip_valid_to,
           LEAST(
               :expiresAt,
               COALESCE(claimed.source_vip_valid_to, :expiresAt)
           ) AS effective_expires_at
    FROM claimed_booking claimed
    JOIN booking.booking booking_row ON booking_row.id = claimed.booking_id
), inserted AS (
    INSERT INTO massage.massage_recovery_credit (
        member_id,
        source_booking_id,
        source_interruption_code,
        source_vip_membership_id,
        source_vip_valid_to,
        granted_at,
        expires_at
    )
    SELECT member_id,
           booking_id,
           :interruptionCode,
           source_vip_membership_id,
           source_vip_valid_to,
           :grantedAt,
           effective_expires_at
    FROM source_booking
    ON CONFLICT (source_booking_id) DO NOTHING
    RETURNING id, credit_code, expires_at
)
SELECT id, credit_code, expires_at
FROM inserted
