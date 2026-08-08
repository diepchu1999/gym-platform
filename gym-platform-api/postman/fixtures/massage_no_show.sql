\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE massage_no_show_target ON COMMIT DROP AS
SELECT booking_row.id
FROM booking.booking booking_row
JOIN member.member_profile member ON member.id = booking_row.member_id
JOIN massage.massage_booking owned ON owned.booking_id = booking_row.id
WHERE member.code = 'MEM-MSG-D3-NOSHOW'
  AND booking_row.status = 'CONFIRMED'
ORDER BY booking_row.created_at DESC
LIMIT 1;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM massage_no_show_target) THEN
        RAISE EXCEPTION 'Create the no-show massage booking in Postman first';
    END IF;
END $$;

UPDATE booking.booking
SET start_time = now() - interval '2 hours',
    end_time = now() - interval '1 hour',
    customer_confirmation_deadline = now() - interval '90 minutes'
WHERE id = (SELECT id FROM massage_no_show_target);

UPDATE booking.booking_resource_slot
SET start_time = now() - interval '2 hours',
    end_time = now() - interval '1 hour'
WHERE booking_id = (SELECT id FROM massage_no_show_target);

SELECT booking_code, status, start_time, customer_confirmation_deadline
FROM booking.booking
WHERE id = (SELECT id FROM massage_no_show_target);

COMMIT;
