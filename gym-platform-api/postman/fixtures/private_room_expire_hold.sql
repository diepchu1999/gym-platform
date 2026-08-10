\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE private_room_expiry_target ON COMMIT DROP AS
SELECT booking_row.id AS booking_id
FROM booking.booking booking_row
JOIN member.member_profile member ON member.id = booking_row.member_id
JOIN privateroom.private_room_booking owned
  ON owned.booking_id = booking_row.id
WHERE member.code = 'MEM-PR-C3-EXPIRY'
  AND booking_row.status = 'PENDING_PAYMENT'
ORDER BY booking_row.created_at DESC
LIMIT 1;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM private_room_expiry_target) THEN
        RAISE EXCEPTION 'No PENDING_PAYMENT private-room booking found for MEM-PR-C3-EXPIRY';
    END IF;
END $$;

UPDATE booking.booking_hold hold_row
SET expires_at = now() - interval '1 minute'
WHERE hold_row.booking_id IN (
    SELECT booking_id FROM private_room_expiry_target
)
  AND hold_row.status = 'HELD';

UPDATE privateroom.private_room_quota_reservation reservation
SET expires_at = now() - interval '1 minute'
WHERE reservation.booking_id IN (
    SELECT booking_id FROM private_room_expiry_target
)
  AND reservation.status = 'HELD';

UPDATE privateroom.private_room_booking owned
SET payment_hold_expires_at = now() - interval '1 minute'
WHERE owned.booking_id IN (
    SELECT booking_id FROM private_room_expiry_target
);

COMMIT;

SELECT booking_row.booking_code,
       booking_row.status,
       hold_row.expires_at AS booking_hold_expires_at,
       reservation.status AS reservation_status,
       reservation.expires_at AS quota_hold_expires_at
FROM booking.booking booking_row
JOIN member.member_profile member ON member.id = booking_row.member_id
LEFT JOIN booking.booking_hold hold_row ON hold_row.booking_id = booking_row.id
LEFT JOIN privateroom.private_room_quota_reservation reservation
  ON reservation.booking_id = booking_row.id
WHERE member.code = 'MEM-PR-C3-EXPIRY'
ORDER BY booking_row.created_at DESC
LIMIT 1;
