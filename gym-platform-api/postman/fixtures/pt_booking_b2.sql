\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE pt_b3_member_ids ON COMMIT DROP AS
SELECT id
FROM member.member_profile
WHERE code IN ('MEM-PT-B3-COMPLETED', 'MEM-PT-B3-NO-HISTORY');

CREATE TEMP TABLE pt_b3_order_ids ON COMMIT DROP AS
SELECT id
FROM payment.customer_order
WHERE idempotency_key IN (
    'p6-b3-pt-order-completed-001',
    'p6-b3-pt-order-no-history-001'
);

CREATE TEMP TABLE pt_b3_booking_ids ON COMMIT DROP AS
SELECT pt_booking.booking_id
FROM pt.pt_booking pt_booking
JOIN pt.pt_session_pass session_pass ON session_pass.id = pt_booking.pt_session_pass_id
WHERE session_pass.member_id IN (SELECT id FROM pt_b3_member_ids);

DELETE FROM pt.pt_booking
WHERE booking_id IN (SELECT booking_id FROM pt_b3_booking_ids);

DELETE FROM booking.booking
WHERE id IN (SELECT booking_id FROM pt_b3_booking_ids);

DELETE FROM pt.pt_session_pass
WHERE member_id IN (SELECT id FROM pt_b3_member_ids)
   OR source_order_id IN (SELECT id FROM pt_b3_order_ids);

DELETE FROM payment.payment
WHERE order_id IN (SELECT id FROM pt_b3_order_ids);

DELETE FROM payment.customer_order_item
WHERE order_id IN (SELECT id FROM pt_b3_order_ids);

DELETE FROM payment.customer_order
WHERE id IN (SELECT id FROM pt_b3_order_ids);

DELETE FROM pt.package_plan_tier
WHERE package_plan_id = (
    SELECT id
    FROM membership.package_plan
    WHERE code = 'PP-PT-B3-4'
);

DELETE FROM pt.trainer_profile
WHERE staff_id = (
    SELECT id
    FROM staff.staff_staff
    WHERE employee_code = 'STF-PT-B3-MAIN'
);

DELETE FROM pt.trainer_tier
WHERE lower(name) IN ('pt b3 standard', 'pt b3 premium');

CREATE TEMP TABLE pt_b2_booking_ids ON COMMIT DROP AS
SELECT pt_booking.booking_id
FROM pt.pt_booking pt_booking
JOIN pt.pt_session_pass session_pass ON session_pass.id = pt_booking.pt_session_pass_id
WHERE session_pass.code IN ('PTP-B2-A', 'PTP-B2-B', 'PTP-B2-LAST');

DELETE FROM pt.pt_booking
WHERE booking_id IN (SELECT booking_id FROM pt_b2_booking_ids);

DELETE FROM booking.booking
WHERE id IN (SELECT booking_id FROM pt_b2_booking_ids);

DELETE FROM pt.pt_session_pass
WHERE code IN ('PTP-B2-A', 'PTP-B2-B', 'PTP-B2-LAST');

DELETE FROM pt.trainer_profile
WHERE code IN ('PTR-B2-A', 'PTR-B2-B');

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-PT-B2', 'PT B2 Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-PT-B3', 'PT B3 Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO pt.trainer_tier (code, name, description, status, sort_order)
VALUES ('PTT-B2-STANDARD', 'PT B2 Standard', 'Local P6.B2 smoke tier', 'ACTIVE', 10)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    description = EXCLUDED.description,
    status = 'ACTIVE',
    sort_order = EXCLUDED.sort_order;

INSERT INTO staff.staff_staff (employee_code, full_name, status)
VALUES
    ('STF-PT-B2-A', 'PT B2 Trainer A', 'ACTIVE'),
    ('STF-PT-B2-B', 'PT B2 Trainer B', 'ACTIVE'),
    ('STF-PT-B3-MAIN', 'PT B3 Main Trainer', 'ACTIVE')
ON CONFLICT (employee_code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    status = 'ACTIVE';

INSERT INTO staff.staff_branch_assignment (staff_id, branch_id, role_id, active)
SELECT staff.id, branch.id, role.id, true
FROM staff.staff_staff staff
JOIN branch.branch_branch branch ON branch.code = 'BR-PT-B2'
JOIN identity.rbac_role role ON role.code = 'PERSONAL_TRAINER'
WHERE staff.employee_code IN ('STF-PT-B2-A', 'STF-PT-B2-B')
ON CONFLICT DO NOTHING;

INSERT INTO staff.staff_branch_assignment (staff_id, branch_id, role_id, active)
SELECT staff.id, branch.id, role.id, true
FROM staff.staff_staff staff
JOIN branch.branch_branch branch ON branch.code = 'BR-PT-B3'
JOIN identity.rbac_role role ON role.code = 'PERSONAL_TRAINER'
WHERE staff.employee_code = 'STF-PT-B3-MAIN'
ON CONFLICT DO NOTHING;

UPDATE staff.staff_branch_assignment assignment
SET active = true
FROM staff.staff_staff staff,
     branch.branch_branch branch,
     identity.rbac_role role
WHERE assignment.staff_id = staff.id
  AND assignment.branch_id = branch.id
  AND assignment.role_id = role.id
  AND staff.employee_code IN ('STF-PT-B2-A', 'STF-PT-B2-B')
  AND branch.code = 'BR-PT-B2'
  AND role.code = 'PERSONAL_TRAINER';

UPDATE staff.staff_branch_assignment assignment
SET active = true
FROM staff.staff_staff staff,
     branch.branch_branch branch,
     identity.rbac_role role
WHERE assignment.staff_id = staff.id
  AND assignment.branch_id = branch.id
  AND assignment.role_id = role.id
  AND staff.employee_code = 'STF-PT-B3-MAIN'
  AND branch.code = 'BR-PT-B3'
  AND role.code = 'PERSONAL_TRAINER';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT fixture.code, fixture.full_name, branch.id, 'ACTIVE'
FROM (VALUES
          ('MEM-PT-B2-A', 'PT B2 Member A'),
          ('MEM-PT-B2-B', 'PT B2 Member B'),
          ('MEM-PT-B2-LAST', 'PT B2 Last Session Member')
     ) AS fixture(code, full_name)
CROSS JOIN branch.branch_branch branch
WHERE branch.code = 'BR-PT-B2'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT fixture.code, fixture.full_name, branch.id, 'ACTIVE'
FROM (VALUES
          ('MEM-PT-B3-COMPLETED', 'PT B3 Completed Member'),
          ('MEM-PT-B3-NO-HISTORY', 'PT B3 No History Member')
     ) AS fixture(code, full_name)
CROSS JOIN branch.branch_branch branch
WHERE branch.code = 'BR-PT-B3'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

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
    'PP-PT-B3-4',
    'PT B3 Standard 4 Sessions',
    'PT_SESSION',
    30,
    3000000.00,
    'VND',
    4,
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

INSERT INTO pt.trainer_profile (
    code,
    staff_id,
    branch_id,
    trainer_tier_id,
    specialties,
    price_per_session,
    currency,
    status
)
SELECT fixture.code,
       staff.id,
       branch.id,
       tier.id,
       'P6.B2 smoke fixture',
       0,
       'VND',
       'ACTIVE'
FROM (VALUES
          ('PTR-B2-A', 'STF-PT-B2-A'),
          ('PTR-B2-B', 'STF-PT-B2-B')
     ) AS fixture(code, employee_code)
JOIN staff.staff_staff staff ON staff.employee_code = fixture.employee_code
CROSS JOIN branch.branch_branch branch
CROSS JOIN pt.trainer_tier tier
WHERE branch.code = 'BR-PT-B2'
  AND tier.code = 'PTT-B2-STANDARD';

INSERT INTO pt.trainer_availability (
    trainer_id,
    branch_id,
    day_of_week,
    start_time,
    end_time
)
SELECT trainer.id,
       trainer.branch_id,
       day_of_week,
       TIME '06:00',
       TIME '22:00'
FROM pt.trainer_profile trainer
CROSS JOIN generate_series(0, 6) AS day_of_week
WHERE trainer.code IN ('PTR-B2-A', 'PTR-B2-B');

INSERT INTO pt.pt_session_pass (
    code,
    member_id,
    trainer_tier_scope_id,
    total_sessions,
    remaining_sessions,
    valid_from,
    valid_to,
    status,
    source_order_id
)
SELECT fixture.pass_code,
       member.id,
       tier.id,
       fixture.total_sessions,
       fixture.remaining_sessions,
       now() - interval '1 day',
       now() + interval '30 days',
       'ACTIVE',
       fixture.source_order_id
FROM (VALUES
          ('PTP-B2-A', 'MEM-PT-B2-A', 2, 2, 99004001::bigint),
          ('PTP-B2-B', 'MEM-PT-B2-B', 2, 2, 99004002::bigint),
          ('PTP-B2-LAST', 'MEM-PT-B2-LAST', 1, 1, 99004003::bigint)
     ) AS fixture(
         pass_code,
         member_code,
         total_sessions,
         remaining_sessions,
         source_order_id
     )
JOIN member.member_profile member ON member.code = fixture.member_code
CROSS JOIN pt.trainer_tier tier
WHERE tier.code = 'PTT-B2-STANDARD';

COMMIT;

SELECT code, remaining_sessions, status, valid_to
FROM pt.pt_session_pass
WHERE code LIKE 'PTP-B2-%'
ORDER BY code;
