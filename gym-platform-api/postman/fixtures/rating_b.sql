\set ON_ERROR_STOP on

BEGIN;

DELETE FROM rating.rating
WHERE booking_id = (
    SELECT id FROM booking.booking WHERE booking_code = 'BKG-RATING-FIXTURE'
);

DELETE FROM pt.pt_booking
WHERE booking_id = (
    SELECT id FROM booking.booking WHERE booking_code = 'BKG-RATING-FIXTURE'
);

DELETE FROM booking.booking
WHERE booking_code = 'BKG-RATING-FIXTURE';

DELETE FROM pt.pt_session_pass
WHERE code = 'PTP-RATING-FIXTURE';

DELETE FROM pt.trainer_profile
WHERE code = 'PTR-RATING-FIXTURE';

DELETE FROM pt.trainer_tier
WHERE code = 'PTT-RATING-FIXTURE';

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-RATING-FIXTURE', 'Rating Fixture Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO staff.staff_staff (employee_code, full_name, status)
VALUES ('STF-RATING-TRAINER', 'Rating Fixture Trainer', 'ACTIVE')
ON CONFLICT (employee_code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    status = 'ACTIVE';

INSERT INTO staff.staff_branch_assignment (staff_id, branch_id, role_id, active)
SELECT staff.id, branch.id, role.id, true
FROM staff.staff_staff staff
JOIN branch.branch_branch branch ON branch.code = 'BR-RATING-FIXTURE'
JOIN identity.rbac_role role ON role.code = 'PERSONAL_TRAINER'
WHERE staff.employee_code = 'STF-RATING-TRAINER'
ON CONFLICT DO NOTHING;

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT 'MEM-RATING-FIXTURE',
       'Rating Fixture Member',
       branch.id,
       'ACTIVE'
FROM branch.branch_branch branch
WHERE branch.code = 'BR-RATING-FIXTURE'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

INSERT INTO pt.trainer_tier (code, name, status, sort_order)
VALUES ('PTT-RATING-FIXTURE', 'Rating Fixture Tier', 'ACTIVE', 900)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE',
    sort_order = EXCLUDED.sort_order;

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
SELECT 'PTR-RATING-FIXTURE',
       staff.id,
       branch.id,
       tier.id,
       'Rating smoke fixture',
       0,
       'VND',
       'ACTIVE'
FROM staff.staff_staff staff
JOIN branch.branch_branch branch ON branch.code = 'BR-RATING-FIXTURE'
JOIN pt.trainer_tier tier ON tier.code = 'PTT-RATING-FIXTURE'
WHERE staff.employee_code = 'STF-RATING-TRAINER';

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
SELECT 'PTP-RATING-FIXTURE',
       member.id,
       tier.id,
       1,
       0,
       now() - interval '30 days',
       now() + interval '1 day',
       'USED_UP',
       99520001
FROM member.member_profile member
JOIN pt.trainer_tier tier ON tier.code = 'PTT-RATING-FIXTURE'
WHERE member.code = 'MEM-RATING-FIXTURE';

INSERT INTO booking.booking (
    booking_code,
    booking_type,
    member_id,
    branch_id,
    start_time,
    end_time,
    status,
    payment_status,
    used_quota_type,
    used_quota_amount
)
SELECT 'BKG-RATING-FIXTURE',
       'PT',
       member.id,
       branch.id,
       now() - interval '2 hours',
       now() - interval '30 minutes',
       'COMPLETED',
       'PAID',
       'PT_SESSION',
       1
FROM member.member_profile member
JOIN branch.branch_branch branch ON branch.code = 'BR-RATING-FIXTURE'
WHERE member.code = 'MEM-RATING-FIXTURE';

INSERT INTO pt.pt_booking (
    booking_id,
    trainer_id,
    duration_minutes,
    price,
    currency,
    completed_by_trainer_at,
    pt_session_pass_id,
    trainer_tier_id
)
SELECT booking.id,
       trainer.id,
       90,
       0,
       'VND',
       booking.end_time,
       session_pass.id,
       trainer.trainer_tier_id
FROM booking.booking booking
JOIN pt.trainer_profile trainer ON trainer.code = 'PTR-RATING-FIXTURE'
JOIN pt.pt_session_pass session_pass ON session_pass.code = 'PTP-RATING-FIXTURE'
WHERE booking.booking_code = 'BKG-RATING-FIXTURE';

-- SQL-only fixture: P8.B intentionally has no staff-facing rating submit API.
INSERT INTO rating.rating (
    subject_type,
    subject_id,
    author_member_id,
    booking_id,
    branch_id,
    rating,
    comment,
    author_visible_to_subject
)
SELECT 'PT',
       trainer.id,
       member.id,
       booking.id,
       booking.branch_id,
       5,
       'Rating fixture comment',
       false
FROM booking.booking booking
JOIN member.member_profile member ON member.code = 'MEM-RATING-FIXTURE'
JOIN pt.trainer_profile trainer ON trainer.code = 'PTR-RATING-FIXTURE'
WHERE booking.booking_code = 'BKG-RATING-FIXTURE';

COMMIT;

SELECT booking.booking_code,
       trainer.code AS trainer_code,
       member.code AS member_code,
       rating.rating,
       rating.author_visible_to_subject
FROM rating.rating rating
JOIN booking.booking booking ON booking.id = rating.booking_id
JOIN pt.trainer_profile trainer ON trainer.id = rating.subject_id
JOIN member.member_profile member ON member.id = rating.author_member_id
WHERE booking.booking_code = 'BKG-RATING-FIXTURE';
