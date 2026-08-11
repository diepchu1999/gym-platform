-- P9.2 CRM no-show tasks enter an unassigned branch queue. Manual task creation
-- still requires an assignee in application code; only event-backed NO_SHOW_CALL
-- rows may be unassigned at the database boundary.
ALTER TABLE crm.crm_care_task
    ALTER COLUMN assigned_to DROP NOT NULL,
    ADD COLUMN source_event_id UUID,
    ADD COLUMN related_booking_code VARCHAR(40),
    ADD CONSTRAINT ck_crm_care_task_system_origin CHECK (
        (
            source_event_id IS NULL
            AND related_booking_code IS NULL
            AND assigned_to IS NOT NULL
        )
        OR (
            source_event_id IS NOT NULL
            AND task_type = 'NO_SHOW_CALL'
            AND related_booking_id IS NOT NULL
            AND related_booking_code IS NOT NULL
            AND btrim(related_booking_code) <> ''
            AND member_id IS NOT NULL
            AND lead_id IS NULL
        )
    );

CREATE UNIQUE INDEX ux_crm_care_task_source_event
    ON crm.crm_care_task(source_event_id)
    WHERE source_event_id IS NOT NULL;

CREATE UNIQUE INDEX ux_crm_no_show_task_booking
    ON crm.crm_care_task(related_booking_id)
    WHERE task_type = 'NO_SHOW_CALL'
      AND source_event_id IS NOT NULL;
