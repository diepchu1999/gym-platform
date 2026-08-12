\set ON_ERROR_STOP on

BEGIN;

DELETE FROM crm.crm_care_task
WHERE source_event_id IN (
    SELECT event_id
    FROM messaging.outbox_event
    WHERE payload ->> 'fixture' = 'P9.2'
);

DELETE FROM messaging.processed_event
WHERE event_id IN (
    SELECT event_id
    FROM messaging.outbox_event
    WHERE payload ->> 'fixture' = 'P9.2'
);

DELETE FROM messaging.outbox_event
WHERE payload ->> 'fixture' = 'P9.2';

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-P9-RELAY', 'P9 Relay Fixture Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT 'MEM-P9-RELAY',
       'P9 Relay Fixture Member',
       branch.id,
       'ACTIVE'
FROM branch.branch_branch branch
WHERE branch.code = 'BR-P9-RELAY'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

DELETE FROM notification.notification_message message
USING member.member_profile member
WHERE message.member_id = member.id
  AND member.code = 'MEM-P9-RELAY';

INSERT INTO messaging.outbox_event (
    aggregate_type, aggregate_id, event_type, payload, occurred_at, next_attempt_at
)
SELECT 'membership',
       9901001,
       'MembershipActivated',
       jsonb_build_object(
           'eventVersion', 1,
           'fixture', 'P9.2',
           'membershipCode', 'MBS-P9-RELAY',
           'memberCode', member.code,
           'packagePlanCode', 'PLAN-P9-RELAY',
           'contractCode', 'CTR-P9-RELAY',
           'saleBranchCode', branch.code,
           'effectiveFrom', now()::text,
           'effectiveTo', (now() + interval '1 year')::text
       ),
       now(),
       now()
FROM branch.branch_branch branch
JOIN member.member_profile member ON member.code = 'MEM-P9-RELAY'
WHERE branch.code = 'BR-P9-RELAY';

INSERT INTO messaging.outbox_event (
    aggregate_type, aggregate_id, event_type, payload, occurred_at, next_attempt_at
)
SELECT 'booking',
       9902001,
       'BookingCreated',
       jsonb_build_object(
           'eventVersion', 1,
           'fixture', 'P9.2',
           'bookingCode', 'BKG-P9-CREATED',
           'bookingType', 'PT',
           'status', 'CONFIRMED',
           'memberId', member.id,
           'branchId', branch.id,
           'startTime', (now() + interval '2 days')::text,
           'endTime', (now() + interval '2 days 90 minutes')::text,
           'createdAt', now()::text,
           'resources', '[]'::jsonb
       ),
       now() + interval '1 millisecond',
       now()
FROM branch.branch_branch branch
JOIN member.member_profile member ON member.code = 'MEM-P9-RELAY'
WHERE branch.code = 'BR-P9-RELAY';

INSERT INTO messaging.outbox_event (
    aggregate_type, aggregate_id, event_type, payload, occurred_at, next_attempt_at
)
SELECT 'booking',
       9902002,
       'BookingCancellationRecorded',
       jsonb_build_object(
           'eventVersion', 1,
           'fixture', 'P9.2',
           'bookingCode', 'BKG-P9-CANCELLED',
           'bookingType', 'PRIVATE_ROOM',
           'memberId', member.id,
           'branchId', branch.id,
           'startTime', (now() + interval '2 days')::text,
           'endTime', (now() + interval '2 days 1 hour')::text,
           'cancelledBy', 'MEMBER',
           'reason', 'P9 relay fixture',
           'cancelledAt', now()::text,
           'restorationEligible', true,
           'refundEligible', false,
           'quotaRestorationEligible', true
       ),
       now() + interval '2 milliseconds',
       now()
FROM branch.branch_branch branch
JOIN member.member_profile member ON member.code = 'MEM-P9-RELAY'
WHERE branch.code = 'BR-P9-RELAY';

INSERT INTO messaging.outbox_event (
    aggregate_type, aggregate_id, event_type, payload, occurred_at, next_attempt_at
)
SELECT 'booking',
       9902003,
       'BookingNoShowRecorded',
       jsonb_build_object(
           'eventVersion', 1,
           'fixture', 'P9.2',
           'bookingCode', 'BKG-P9-NO-SHOW',
           'bookingType', 'GROUP_CLASS',
           'memberId', member.id,
           'branchId', branch.id,
           'startTime', (now() - interval '1 hour')::text,
           'endTime', now()::text,
           'noShowAt', (now() - interval '30 minutes')::text,
           'restorationEligible', false,
           'refundEligible', false,
           'quotaRestorationEligible', false
       ),
       now() + interval '3 milliseconds',
       now()
FROM branch.branch_branch branch
JOIN member.member_profile member ON member.code = 'MEM-P9-RELAY'
WHERE branch.code = 'BR-P9-RELAY';

COMMIT;

SELECT event_id, aggregate_type, event_type, status
FROM messaging.outbox_event
WHERE payload ->> 'fixture' = 'P9.2'
ORDER BY occurred_at, id;
