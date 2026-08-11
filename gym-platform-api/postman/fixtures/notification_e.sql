\set ON_ERROR_STOP on

BEGIN;

DELETE FROM notification.notification_message
WHERE message_code = 'NTF-P8E-FIXTURE';

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES (
    'BR-NOTIFICATION-FIXTURE',
    'Notification Fixture Branch',
    'Ho Chi Minh City',
    'ACTIVE'
)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT 'MEM-NOTIFICATION-FIXTURE',
       'Notification Fixture Member',
       branch.id,
       'ACTIVE'
FROM branch.branch_branch branch
WHERE branch.code = 'BR-NOTIFICATION-FIXTURE'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

-- SQL-only fixture: P8.E intentionally exposes no enqueue or delivery endpoint.
INSERT INTO notification.notification_message (
    message_code,
    branch_id,
    member_id,
    channel,
    template_code,
    payload,
    status,
    scheduled_at
)
SELECT 'NTF-P8E-FIXTURE',
       branch.id,
       member.id,
       'SMS',
       'BOOKING_REMINDER',
       '{"bookingCode":"BKG-NOTIFICATION-FIXTURE"}'::jsonb,
       'PENDING',
       now() + interval '15 minutes'
FROM branch.branch_branch branch
JOIN member.member_profile member
  ON member.code = 'MEM-NOTIFICATION-FIXTURE'
WHERE branch.code = 'BR-NOTIFICATION-FIXTURE';

COMMIT;

SELECT message.message_code,
       branch.code AS branch_code,
       member.code AS member_code,
       message.channel,
       message.status,
       message.retry_count
FROM notification.notification_message message
JOIN branch.branch_branch branch ON branch.id = message.branch_id
LEFT JOIN member.member_profile member ON member.id = message.member_id
WHERE message.message_code = 'NTF-P8E-FIXTURE';

