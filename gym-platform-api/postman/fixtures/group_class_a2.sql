\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE group_class_fixture_booking_ids ON COMMIT DROP AS
SELECT class_booking.booking_id
FROM groupclass.class_booking class_booking
JOIN groupclass.class_session class_session
  ON class_session.id = class_booking.class_session_id
WHERE class_session.code IN (
    'GCS-A2-FINAL',
    'GCS-A2-DUPLICATE',
    'GCS-A2-TRIAL-A',
    'GCS-A2-TRIAL-B',
    'GCS-A3-SALE-CANCEL',
    'GCS-A3-ATTENDANCE'
);

DELETE FROM booking.booking
WHERE id IN (SELECT booking_id FROM group_class_fixture_booking_ids);

DELETE FROM groupclass.class_booking
WHERE class_session_id IN (
    SELECT id
    FROM groupclass.class_session
    WHERE code IN (
        'GCS-A2-FINAL',
        'GCS-A2-DUPLICATE',
        'GCS-A2-TRIAL-A',
        'GCS-A2-TRIAL-B',
        'GCS-A3-SALE-CANCEL',
        'GCS-A3-ATTENDANCE'
    )
);

CREATE TEMP TABLE group_class_fixture_order_ids ON COMMIT DROP AS
SELECT id
FROM payment.customer_order
WHERE idempotency_key = 'p6-a3-class-pass-order-001';

DELETE FROM payment.payment
WHERE order_id IN (SELECT id FROM group_class_fixture_order_ids);

DELETE FROM groupclass.class_pass
WHERE source_order_id IN (SELECT id FROM group_class_fixture_order_ids);

DELETE FROM payment.customer_order_item
WHERE order_id IN (SELECT id FROM group_class_fixture_order_ids);

DELETE FROM payment.customer_order
WHERE id IN (SELECT id FROM group_class_fixture_order_ids);

DELETE FROM groupclass.class_pass
WHERE code IN ('GCP-A2-A', 'GCP-A2-B');

DELETE FROM groupclass.class_session
WHERE code IN (
    'GCS-A2-FINAL',
    'GCS-A2-DUPLICATE',
    'GCS-A2-TRIAL-A',
    'GCS-A2-TRIAL-B',
    'GCS-A3-SALE-CANCEL',
    'GCS-A3-ATTENDANCE'
);

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-GROUP-A2', 'Group Class A2 Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO branch.branch_room (
    branch_id,
    code,
    name,
    room_type,
    capacity,
    status
)
SELECT id, 'ROOM-GROUP-A2', 'Group Class Room', 'CLASS_ROOM', 30, 'AVAILABLE'
FROM branch.branch_branch
WHERE code = 'BR-GROUP-A2'
ON CONFLICT (branch_id, code) DO UPDATE
SET room_type = 'CLASS_ROOM',
    capacity = 30,
    status = 'AVAILABLE';

INSERT INTO staff.staff_staff (employee_code, full_name, status)
VALUES ('STF-GROUP-A2', 'Group Class Instructor', 'ACTIVE')
ON CONFLICT (employee_code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    status = 'ACTIVE';

INSERT INTO staff.staff_branch_assignment (staff_id, branch_id, role_id, active)
SELECT staff.id, branch.id, role.id, true
FROM staff.staff_staff staff
JOIN branch.branch_branch branch ON branch.code = 'BR-GROUP-A2'
JOIN identity.rbac_role role ON role.code = 'CLASS_INSTRUCTOR'
WHERE staff.employee_code = 'STF-GROUP-A2'
ON CONFLICT DO NOTHING;

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT fixture.code, fixture.full_name, branch.id, 'ACTIVE'
FROM (VALUES
          ('MEM-GROUP-A2-A', 'Group Class Member A'),
          ('MEM-GROUP-A2-B', 'Group Class Member B'),
          ('MEM-GROUP-A2-TRIAL', 'Group Class Trial Member'),
          ('MEM-GROUP-A3-SALE', 'Group Class Sale Member')
     ) AS fixture(code, full_name)
CROSS JOIN branch.branch_branch branch
WHERE branch.code = 'BR-GROUP-A2'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

DELETE FROM kyc.trial_usage
WHERE member_id = (
    SELECT id FROM member.member_profile WHERE code = 'MEM-GROUP-A2-TRIAL'
);

INSERT INTO kyc.trial_usage (
    member_id,
    identity_number_hash,
    trial_started_at,
    trial_ended_at,
    status
)
SELECT id,
       'group-class-a2-trial-identity-hash',
       now() - interval '1 day',
       now() + interval '6 days',
       'ACTIVE'
FROM member.member_profile
WHERE code = 'MEM-GROUP-A2-TRIAL';

INSERT INTO groupclass.class_type (code, name, description)
VALUES ('GCT-A2-YOGA', 'A2 Yoga', 'Local-only P6.A2 smoke fixture')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    description = EXCLUDED.description;

INSERT INTO membership.package_plan (
    code,
    name,
    package_type,
    duration_days,
    price,
    currency,
    total_sessions,
    installment_allowed,
    is_active
)
VALUES (
    'PP-GROUP-A3-10',
    'Group Class 10 Sessions',
    'CLASS_PASS',
    30,
    300000.00,
    'VND',
    10,
    false,
    true
)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    package_type = EXCLUDED.package_type,
    duration_days = EXCLUDED.duration_days,
    price = EXCLUDED.price,
    currency = EXCLUDED.currency,
    total_sessions = EXCLUDED.total_sessions,
    installment_allowed = EXCLUDED.installment_allowed,
    is_active = EXCLUDED.is_active;

WITH refs AS (
    SELECT type.id AS class_type_id,
           branch.id AS branch_id,
           room.id AS room_id,
           instructor.id AS instructor_id
    FROM groupclass.class_type type
    JOIN branch.branch_branch branch ON branch.code = 'BR-GROUP-A2'
    JOIN branch.branch_room room
      ON room.branch_id = branch.id
     AND room.code = 'ROOM-GROUP-A2'
    JOIN staff.staff_staff instructor
      ON instructor.employee_code = 'STF-GROUP-A2'
    WHERE type.code = 'GCT-A2-YOGA'
), fixture(code, start_time, end_time, capacity) AS (
    VALUES
        ('GCS-A2-FINAL',     now() + interval '2 days', now() + interval '2 days 1 hour', 1),
        ('GCS-A2-DUPLICATE', now() + interval '3 days', now() + interval '3 days 1 hour', 3),
        ('GCS-A2-TRIAL-A',   now() + interval '4 days', now() + interval '4 days 1 hour', 5),
        ('GCS-A2-TRIAL-B',   now() + interval '5 days', now() + interval '5 days 1 hour', 5),
        ('GCS-A3-SALE-CANCEL', now() + interval '6 days', now() + interval '6 days 1 hour', 10),
        ('GCS-A3-ATTENDANCE',  now() + interval '7 days', now() + interval '7 days 1 hour', 10)
)
INSERT INTO groupclass.class_session (
    code,
    class_type_id,
    branch_id,
    room_id,
    instructor_id,
    start_time,
    end_time,
    capacity,
    booked_count,
    status
)
SELECT fixture.code,
       refs.class_type_id,
       refs.branch_id,
       refs.room_id,
       refs.instructor_id,
       fixture.start_time,
       fixture.end_time,
       fixture.capacity,
       0,
       'OPEN_FOR_BOOKING'
FROM fixture
CROSS JOIN refs;

INSERT INTO groupclass.class_pass (
    code,
    member_id,
    class_type_scope,
    total_sessions,
    remaining_sessions,
    valid_from,
    valid_to,
    status
)
SELECT pass.code,
       member.id,
       type.id,
       10,
       10,
       now() - interval '1 day',
       now() + interval '30 days',
       'ACTIVE'
FROM (VALUES
          ('GCP-A2-A', 'MEM-GROUP-A2-A'),
          ('GCP-A2-B', 'MEM-GROUP-A2-B')
     ) AS pass(code, member_code)
JOIN member.member_profile member ON member.code = pass.member_code
CROSS JOIN groupclass.class_type type
WHERE type.code = 'GCT-A2-YOGA';

COMMIT;

SELECT code, capacity, booked_count, status, start_time
FROM groupclass.class_session
WHERE code LIKE 'GCS-A2-%' OR code LIKE 'GCS-A3-%'
ORDER BY start_time;
