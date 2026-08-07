\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM branch.branch_branch WHERE status = 'ACTIVE') THEN
        RAISE EXCEPTION 'Booking interruption fixture requires an active branch';
    END IF;
END $$;

DELETE FROM booking.booking
WHERE booking_code IN (
    'BKG-INT-INJURY',
    'BKG-INT-FACILITY',
    'BKG-INT-TRAINER',
    'BKG-INT-CUSTOMER',
    'BKG-INT-OTHER',
    'BKG-INT-REASSIGN',
    'BKG-INT-BLOCKER'
);

WITH active_branch AS (
    SELECT id
    FROM branch.branch_branch
    WHERE status = 'ACTIVE'
    ORDER BY id
    LIMIT 1
), fixture_member(code, full_name) AS (
    VALUES
        ('MB-INT-INJURY', 'Interruption Injury Fixture'),
        ('MB-INT-FACILITY', 'Interruption Facility Fixture'),
        ('MB-INT-TRAINER', 'Interruption Trainer Fixture'),
        ('MB-INT-CUSTOMER', 'Interruption Customer Fixture'),
        ('MB-INT-OTHER', 'Interruption Other Fixture'),
        ('MB-INT-REASSIGN', 'Interruption Reassignment Fixture'),
        ('MB-INT-BLOCKER', 'Interruption Resource Blocker Fixture')
)
INSERT INTO member.member_profile (
    code,
    full_name,
    home_branch_id,
    status
)
SELECT fixture_member.code,
       fixture_member.full_name,
       active_branch.id,
       'ACTIVE'
FROM fixture_member
CROSS JOIN active_branch
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

WITH active_branch AS (
    SELECT id
    FROM branch.branch_branch
    WHERE status = 'ACTIVE'
    ORDER BY id
    LIMIT 1
), fixture(booking_code, member_code, resource_id) AS (
    VALUES
        ('BKG-INT-INJURY', 'MB-INT-INJURY', 992100::bigint),
        ('BKG-INT-FACILITY', 'MB-INT-FACILITY', 992101::bigint),
        ('BKG-INT-TRAINER', 'MB-INT-TRAINER', 992102::bigint),
        ('BKG-INT-CUSTOMER', 'MB-INT-CUSTOMER', 992103::bigint),
        ('BKG-INT-OTHER', 'MB-INT-OTHER', 992104::bigint),
        ('BKG-INT-REASSIGN', 'MB-INT-REASSIGN', 992105::bigint),
        ('BKG-INT-BLOCKER', 'MB-INT-BLOCKER', 992106::bigint)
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
           member.id,
           active_branch.id,
           now() - interval '30 minutes',
           now() + interval '60 minutes',
           'IN_PROGRESS',
           'PAID'
    FROM fixture
    JOIN member.member_profile member ON member.code = fixture.member_code
    CROSS JOIN active_branch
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

INSERT INTO booking.booking_event (booking_id, event_type, actor_type, note)
SELECT id,
       'STARTED',
       'SYSTEM',
       'SQL smoke-test fixture for BR-056..059; not a production booking path'
FROM booking.booking
WHERE booking_code LIKE 'BKG-INT-%';

COMMIT;

SELECT booking_code, status, start_time, end_time
FROM booking.booking
WHERE booking_code LIKE 'BKG-INT-%'
ORDER BY booking_code;
