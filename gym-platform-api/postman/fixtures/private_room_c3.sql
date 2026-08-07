\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE private_room_fixture_member_ids ON COMMIT DROP AS
SELECT id
FROM member.member_profile
WHERE code LIKE 'MEM-PR-C3-%';

CREATE TEMP TABLE private_room_fixture_booking_ids ON COMMIT DROP AS
SELECT booking_id
FROM privateroom.private_room_booking
WHERE member_id IN (SELECT id FROM private_room_fixture_member_ids);

CREATE TEMP TABLE private_room_fixture_order_ids ON COMMIT DROP AS
SELECT DISTINCT item.order_id
FROM payment.customer_order_item item
WHERE item.item_type = 'SESSION'
  AND item.ref_id IN (SELECT booking_id FROM private_room_fixture_booking_ids);

DELETE FROM payment.payment
WHERE order_id IN (SELECT order_id FROM private_room_fixture_order_ids);

DELETE FROM payment.customer_order_item
WHERE order_id IN (SELECT order_id FROM private_room_fixture_order_ids);

DELETE FROM payment.customer_order
WHERE id IN (SELECT order_id FROM private_room_fixture_order_ids);

DELETE FROM privateroom.private_room_quota_reservation
WHERE booking_id IN (SELECT booking_id FROM private_room_fixture_booking_ids);

DELETE FROM privateroom.private_room_booking
WHERE booking_id IN (SELECT booking_id FROM private_room_fixture_booking_ids);

DELETE FROM booking.booking
WHERE id IN (SELECT booking_id FROM private_room_fixture_booking_ids);

DELETE FROM privateroom.private_room_quota
WHERE member_id IN (SELECT id FROM private_room_fixture_member_ids);

DELETE FROM privateroom.private_room
WHERE branch_id = (
    SELECT id FROM branch.branch_branch WHERE code = 'BR-PR-C3'
);

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-PR-C3', 'Private Room C3 Branch', 'Ho Chi Minh City', 'ACTIVE')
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
       'PRIVATE_ROOM',
       4,
       'AVAILABLE'
FROM branch.branch_branch branch
CROSS JOIN (VALUES
    ('ROOM-PR-C3-A', 'Private Room C3 A'),
    ('ROOM-PR-C3-B', 'Private Room C3 B'),
    ('ROOM-PR-C3-C', 'Private Room C3 C')
) AS fixture(code, name)
WHERE branch.code = 'BR-PR-C3'
ON CONFLICT (branch_id, code) DO UPDATE
SET name = EXCLUDED.name,
    room_type = 'PRIVATE_ROOM',
    capacity = 4,
    status = 'AVAILABLE';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT fixture.code,
       fixture.full_name,
       branch.id,
       'ACTIVE'
FROM (VALUES
    ('MEM-PR-C3-VIP-QUOTA', 'Private Room VIP Quota'),
    ('MEM-PR-C3-VIP-MIXED', 'Private Room VIP Mixed'),
    ('MEM-PR-C3-NON-VIP', 'Private Room Non VIP'),
    ('MEM-PR-C3-CANCEL', 'Private Room Cancel'),
    ('MEM-PR-C3-EXPIRY', 'Private Room Expiry'),
    ('MEM-PR-C3-RACE-A', 'Private Room Race A'),
    ('MEM-PR-C3-RACE-B', 'Private Room Race B'),
    ('MEM-PR-C3-QUOTA-RACE', 'Private Room Quota Race')
) AS fixture(code, full_name)
CROSS JOIN branch.branch_branch branch
WHERE branch.code = 'BR-PR-C3'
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
    private_room_minutes_per_month,
    installment_allowed,
    is_active
)
VALUES (
    'PP-PR-C3-VIP-60',
    'Private Room C3 VIP 60 Minutes',
    'VIP',
    365,
    1000000,
    'VND',
    true,
    60,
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
    private_room_minutes_per_month = 60,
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
SELECT 'MBS-PR-C3-' || member.code,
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
    'MEM-PR-C3-VIP-QUOTA',
    'MEM-PR-C3-VIP-MIXED',
    'MEM-PR-C3-CANCEL',
    'MEM-PR-C3-EXPIRY',
    'MEM-PR-C3-QUOTA-RACE'
)
  AND plan.code = 'PP-PR-C3-VIP-60'
  AND branch.code = 'BR-PR-C3'
ON CONFLICT (code) DO UPDATE
SET member_id = EXCLUDED.member_id,
    package_plan_id = EXCLUDED.package_plan_id,
    sale_branch_id = EXCLUDED.sale_branch_id,
    status = 'ACTIVE',
    effective_from = EXCLUDED.effective_from,
    effective_to = EXCLUDED.effective_to;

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
WHERE member.code LIKE 'MEM-PR-C3-%'
ORDER BY member.code;
