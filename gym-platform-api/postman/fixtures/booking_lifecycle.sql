\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM member.member_profile WHERE status = 'ACTIVE') THEN
        RAISE EXCEPTION 'Booking fixture requires at least one ACTIVE member';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM branch.branch_branch WHERE status = 'ACTIVE') THEN
        RAISE EXCEPTION 'Booking fixture requires at least one active branch';
    END IF;
END $$;

DELETE FROM booking.booking
WHERE booking_code IN (
    'BKG-LIFECYCLE-FIXTURE',
    'BKG-NOSHOW-FIXTURE',
    'BKG-CANCEL-FIXTURE',
    'BKG-HOLD-FIXTURE'
);

WITH refs AS (
    SELECT member.id AS member_id, branch.id AS branch_id
    FROM member.member_profile member
    CROSS JOIN branch.branch_branch branch
    WHERE member.status = 'ACTIVE'
      AND branch.status = 'ACTIVE'
    ORDER BY member.id, branch.id
    LIMIT 1
), fixture(booking_code, start_time, end_time, resource_id, status, payment_status) AS (
    VALUES
        ('BKG-LIFECYCLE-FIXTURE', now() + interval '1 hour',  now() + interval '2 hours',  990001::bigint, 'CONFIRMED',       'PAID'),
        ('BKG-NOSHOW-FIXTURE',    now() - interval '31 minutes', now() + interval '29 minutes', 990002::bigint, 'CONFIRMED',    'PAID'),
        ('BKG-CANCEL-FIXTURE',    now() + interval '11 hours', now() + interval '12 hours', 990003::bigint, 'CONFIRMED',       'PAID'),
        ('BKG-HOLD-FIXTURE',      now() + interval '1 hour',  now() + interval '2 hours',  990004::bigint, 'PENDING_PAYMENT', 'PENDING_PAYMENT')
), inserted AS (
    INSERT INTO booking.booking (
        booking_code,
        booking_type,
        member_id,
        branch_id,
        start_time,
        end_time,
        status,
        payment_status
    )
    SELECT fixture.booking_code,
           'PRIVATE_ROOM',
           refs.member_id,
           refs.branch_id,
           fixture.start_time,
           fixture.end_time,
           fixture.status,
           fixture.payment_status
    FROM fixture
    CROSS JOIN refs
    RETURNING id, booking_code, start_time, end_time
)
INSERT INTO booking.booking_resource_slot (
    booking_id,
    resource_type,
    resource_id,
    start_time,
    end_time
)
SELECT inserted.id,
       'PRIVATE_ROOM',
       fixture.resource_id,
       inserted.start_time,
       inserted.end_time
FROM inserted
JOIN fixture ON fixture.booking_code = inserted.booking_code;

INSERT INTO booking.booking_hold (booking_id, expires_at, status)
SELECT id, now() - interval '1 minute', 'HELD'
FROM booking.booking
WHERE booking_code = 'BKG-HOLD-FIXTURE';

INSERT INTO booking.booking_event (booking_id, event_type, actor_type, note)
SELECT id, 'CREATED', 'SYSTEM', 'SQL smoke-test fixture; not a production booking path'
FROM booking.booking
WHERE booking_code IN (
    'BKG-LIFECYCLE-FIXTURE',
    'BKG-NOSHOW-FIXTURE',
    'BKG-CANCEL-FIXTURE',
    'BKG-HOLD-FIXTURE'
);

COMMIT;

SELECT booking_code, status, start_time, end_time
FROM booking.booking
WHERE booking_code LIKE 'BKG-%-FIXTURE'
ORDER BY booking_code;
