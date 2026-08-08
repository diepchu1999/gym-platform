\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE massage_fixture_member_ids ON COMMIT DROP AS
SELECT id
FROM member.member_profile
WHERE code LIKE 'MEM-MSG-D3-%';

CREATE TEMP TABLE massage_fixture_booking_ids ON COMMIT DROP AS
SELECT booking_id
FROM massage.massage_booking
WHERE booking_id IN (
    SELECT id
    FROM booking.booking
    WHERE member_id IN (SELECT id FROM massage_fixture_member_ids)
);

CREATE TEMP TABLE massage_fixture_order_ids ON COMMIT DROP AS
SELECT id
FROM payment.customer_order
WHERE order_type = 'MASSAGE'
  AND member_id IN (SELECT id FROM massage_fixture_member_ids);

DELETE FROM payment.payment
WHERE order_id IN (SELECT id FROM massage_fixture_order_ids);

DELETE FROM payment.customer_order_item
WHERE order_id IN (SELECT id FROM massage_fixture_order_ids);

DELETE FROM payment.customer_order
WHERE id IN (SELECT id FROM massage_fixture_order_ids);

DELETE FROM massage.massage_booking
WHERE booking_id IN (SELECT booking_id FROM massage_fixture_booking_ids);

DELETE FROM booking.booking
WHERE id IN (SELECT booking_id FROM massage_fixture_booking_ids);

DELETE FROM massage.massage_weekly_usage
WHERE member_id IN (SELECT id FROM massage_fixture_member_ids);

DELETE FROM massage.massage_staff_availability
WHERE staff_id IN (
    SELECT id
    FROM staff.staff_staff
    WHERE employee_code IN ('STF-MSG-D3-A', 'STF-MSG-D3-B')
);

DELETE FROM massage.massage_room
WHERE branch_id = (
    SELECT id FROM branch.branch_branch WHERE code = 'BR-MSG-D3'
);

DELETE FROM massage.massage_service
WHERE name LIKE 'Massage D3 %';

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-MSG-D3', 'Massage D3 Branch', 'Ho Chi Minh City', 'ACTIVE')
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
SELECT branch.id,
       fixture.code,
       fixture.name,
       'MASSAGE_ROOM',
       2,
       'AVAILABLE'
FROM branch.branch_branch branch
CROSS JOIN (VALUES
    ('ROOM-MSG-D3-A', 'Massage D3 Room A'),
    ('ROOM-MSG-D3-B', 'Massage D3 Room B'),
    ('ROOM-MSG-D3-C', 'Massage D3 Room C')
) AS fixture(code, name)
WHERE branch.code = 'BR-MSG-D3'
ON CONFLICT (branch_id, code) DO UPDATE
SET name = EXCLUDED.name,
    room_type = 'MASSAGE_ROOM',
    capacity = 2,
    status = 'AVAILABLE';

INSERT INTO staff.staff_staff (employee_code, full_name, status)
VALUES
    ('STF-MSG-D3-A', 'Massage D3 Staff A', 'ACTIVE'),
    ('STF-MSG-D3-B', 'Massage D3 Staff B', 'ACTIVE')
ON CONFLICT (employee_code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    status = 'ACTIVE';

INSERT INTO staff.staff_branch_assignment (staff_id, branch_id, role_id, active)
SELECT staff.id, branch.id, role.id, true
FROM staff.staff_staff staff
JOIN branch.branch_branch branch ON branch.code = 'BR-MSG-D3'
JOIN identity.rbac_role role ON role.code = 'MASSAGE_STAFF'
WHERE staff.employee_code IN ('STF-MSG-D3-A', 'STF-MSG-D3-B')
ON CONFLICT DO NOTHING;

UPDATE staff.staff_branch_assignment assignment
SET active = true
FROM staff.staff_staff staff,
     branch.branch_branch branch,
     identity.rbac_role role
WHERE assignment.staff_id = staff.id
  AND assignment.branch_id = branch.id
  AND assignment.role_id = role.id
  AND staff.employee_code IN ('STF-MSG-D3-A', 'STF-MSG-D3-B')
  AND branch.code = 'BR-MSG-D3'
  AND role.code = 'MASSAGE_STAFF';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT fixture.code,
       fixture.full_name,
       branch.id,
       'ACTIVE'
FROM (VALUES
    ('MEM-MSG-D3-FREE', 'Massage D3 Free Member'),
    ('MEM-MSG-D3-CANCEL', 'Massage D3 Cancel Member'),
    ('MEM-MSG-D3-NOSHOW', 'Massage D3 No Show Member'),
    ('MEM-MSG-D3-VIP-PAID', 'Massage D3 Exhausted VIP'),
    ('MEM-MSG-D3-NONVIP', 'Massage D3 Non VIP'),
    ('MEM-MSG-D3-ROOM-A', 'Massage D3 Room Race A'),
    ('MEM-MSG-D3-ROOM-B', 'Massage D3 Room Race B'),
    ('MEM-MSG-D3-STAFF-A', 'Massage D3 Staff Race A'),
    ('MEM-MSG-D3-STAFF-B', 'Massage D3 Staff Race B'),
    ('MEM-MSG-D3-QUOTA', 'Massage D3 Quota Race')
) AS fixture(code, full_name)
CROSS JOIN branch.branch_branch branch
WHERE branch.code = 'BR-MSG-D3'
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
    is_vip,
    massage_free_per_week,
    installment_allowed,
    is_active
)
VALUES (
    'PP-MSG-D3-VIP-1',
    'Massage D3 VIP One Free Session',
    'VIP',
    365,
    1000000,
    'VND',
    true,
    1,
    false,
    true
)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    package_type = 'VIP',
    duration_days = 365,
    price = EXCLUDED.price,
    currency = 'VND',
    is_vip = true,
    massage_free_per_week = 1,
    installment_allowed = false,
    is_active = true;

INSERT INTO membership.membership (
    code,
    member_id,
    package_plan_id,
    contract_id,
    sale_branch_id,
    status,
    effective_from,
    effective_to
)
SELECT 'MBS-MSG-D3-' || member.code,
       member.id,
       plan.id,
       NULL,
       branch.id,
       'ACTIVE',
       now() - interval '1 day',
       now() + interval '365 days'
FROM member.member_profile member
CROSS JOIN membership.package_plan plan
CROSS JOIN branch.branch_branch branch
WHERE member.code IN (
    'MEM-MSG-D3-FREE',
    'MEM-MSG-D3-CANCEL',
    'MEM-MSG-D3-NOSHOW',
    'MEM-MSG-D3-VIP-PAID',
    'MEM-MSG-D3-QUOTA'
)
  AND plan.code = 'PP-MSG-D3-VIP-1'
  AND branch.code = 'BR-MSG-D3'
ON CONFLICT (code) DO UPDATE
SET member_id = EXCLUDED.member_id,
    package_plan_id = EXCLUDED.package_plan_id,
    sale_branch_id = EXCLUDED.sale_branch_id,
    status = 'ACTIVE',
    effective_from = EXCLUDED.effective_from,
    effective_to = EXCLUDED.effective_to;

INSERT INTO massage.massage_weekly_usage (
    member_id,
    week_start_date,
    total_free_count,
    free_used_count
)
SELECT member.id,
       date_trunc(
           'week',
           (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
       )::date + 7,
       1,
       1
FROM member.member_profile member
WHERE member.code = 'MEM-MSG-D3-VIP-PAID';

COMMIT;

SELECT member.code,
       EXISTS (
           SELECT 1
           FROM membership.membership membership_row
           JOIN membership.package_plan plan
             ON plan.id = membership_row.package_plan_id
           WHERE membership_row.member_id = member.id
             AND membership_row.status = 'ACTIVE'
             AND plan.is_vip
       ) AS vip
FROM member.member_profile member
WHERE member.code LIKE 'MEM-MSG-D3-%'
ORDER BY member.code;
