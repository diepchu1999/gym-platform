-- P12: close BR-058 for group classes and massage bookings.

ALTER TABLE groupclass.class_session
    DROP CONSTRAINT class_session_status_check;

ALTER TABLE groupclass.class_session
    ADD CONSTRAINT class_session_status_check CHECK (status IN (
        'SCHEDULED',
        'OPEN_FOR_BOOKING',
        'FULL',
        'ONGOING',
        'COMPLETED',
        'CANCELLED',
        'ABORTED'
    ));

-- Dropping and rebuilding these GiST exclusion constraints takes ACCESS EXCLUSIVE
-- locks on groupclass.class_session. Schedule this migration carefully once the
-- table is large because writes are blocked while PostgreSQL rebuilds the indexes.
ALTER TABLE groupclass.class_session
    DROP CONSTRAINT ex_class_room,
    DROP CONSTRAINT ex_class_instructor;

ALTER TABLE groupclass.class_session ADD CONSTRAINT ex_class_room
    EXCLUDE USING gist (
        room_id WITH =,
        tstzrange(start_time, end_time) WITH &&
    ) WHERE (status NOT IN ('CANCELLED', 'ABORTED'));

ALTER TABLE groupclass.class_session ADD CONSTRAINT ex_class_instructor
    EXCLUDE USING gist (
        instructor_id WITH =,
        tstzrange(start_time, end_time) WITH &&
    ) WHERE (status NOT IN ('CANCELLED', 'ABORTED'));

CREATE SEQUENCE groupclass.class_session_incident_code_seq;

CREATE TABLE groupclass.class_session_incident (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_code       VARCHAR(30) NOT NULL UNIQUE DEFAULT (
        'GCI-' || to_char(
            nextval('groupclass.class_session_incident_code_seq'),
            'FM000000'
        )
    ),
    class_session_id    BIGINT NOT NULL UNIQUE
        REFERENCES groupclass.class_session(id),
    branch_id           BIGINT NOT NULL, -- snapshot logical ref -> branch.branch
    reason              VARCHAR(50) NOT NULL CHECK (reason IN (
        'STAFF_NEGLIGENCE_SERIOUS_INJURY',
        'FACILITY_INCIDENT'
    )),
    created_by_staff_id BIGINT NOT NULL, -- logical ref -> staff.staff
    occurred_at         timestamptz NOT NULL,
    created_at          timestamptz NOT NULL DEFAULT now()
);

ALTER SEQUENCE groupclass.class_session_incident_code_seq
    OWNED BY groupclass.class_session_incident.incident_code;

CREATE INDEX ix_class_session_incident_branch_occurred
    ON groupclass.class_session_incident(branch_id, occurred_at DESC, id DESC);

ALTER TABLE booking.booking_interruption
    ADD COLUMN source_group_incident_code VARCHAR(30);

CREATE UNIQUE INDEX ux_interruption_group_incident_booking
    ON booking.booking_interruption(source_group_incident_code, booking_id)
    WHERE source_group_incident_code IS NOT NULL;

CREATE INDEX ix_interruption_group_incident_status
    ON booking.booking_interruption(
        source_group_incident_code,
        approval_status,
        occurred_at,
        id
    )
    WHERE source_group_incident_code IS NOT NULL;

CREATE SEQUENCE massage.massage_recovery_credit_code_seq;

CREATE TABLE massage.massage_recovery_credit (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    credit_code              VARCHAR(30) NOT NULL UNIQUE DEFAULT (
        'MRC-' || to_char(
            nextval('massage.massage_recovery_credit_code_seq'),
            'FM000000'
        )
    ),
    member_id                BIGINT NOT NULL, -- logical ref -> member.member_profile
    source_booking_id        BIGINT NOT NULL UNIQUE, -- logical ref -> booking.booking
    source_interruption_code VARCHAR(30) NOT NULL UNIQUE,
    source_vip_membership_id BIGINT NOT NULL, -- logical ref -> membership.membership
    source_vip_valid_to      timestamptz,
    granted_at               timestamptz NOT NULL,
    expires_at               timestamptz NOT NULL,
    consumed_by_booking_id   BIGINT UNIQUE, -- logical ref -> booking.booking
    consumed_at              timestamptz,
    created_at               timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_massage_recovery_credit_consumption CHECK (
        (consumed_by_booking_id IS NULL AND consumed_at IS NULL)
        OR
        (consumed_by_booking_id IS NOT NULL AND consumed_at IS NOT NULL)
    )
);

ALTER SEQUENCE massage.massage_recovery_credit_code_seq
    OWNED BY massage.massage_recovery_credit.credit_code;

CREATE INDEX ix_massage_recovery_credit_available
    ON massage.massage_recovery_credit(member_id, expires_at, id)
    WHERE consumed_at IS NULL;

ALTER TABLE massage.massage_booking
    ADD COLUMN recovery_credit_id BIGINT
        REFERENCES massage.massage_recovery_credit(id),
    ADD COLUMN source_vip_membership_id BIGINT,
    ADD COLUMN source_vip_valid_to timestamptz;

CREATE UNIQUE INDEX ux_massage_booking_recovery_credit
    ON massage.massage_booking(recovery_credit_id)
    WHERE recovery_credit_id IS NOT NULL;

-- Best-effort snapshot for legacy free bookings. Runtime writes always provide the
-- source VIP membership; missing historical logical references remain NULL and
-- fail closed instead of inventing an expiry date.
UPDATE massage.massage_booking massage_booking
SET source_vip_membership_id = source.membership_id,
    source_vip_valid_to = source.effective_to
FROM booking.booking booking_row
JOIN LATERAL (
    SELECT membership_row.id AS membership_id,
           membership_row.effective_to
    FROM membership.membership membership_row
    JOIN membership.package_plan plan
      ON plan.id = membership_row.package_plan_id
    WHERE membership_row.member_id = booking_row.member_id
      AND plan.is_vip
      AND COALESCE(plan.massage_free_per_week, 0) > 0
      AND (
          membership_row.effective_from IS NULL
          OR membership_row.effective_from <= booking_row.start_time
      )
      AND (
          membership_row.effective_to IS NULL
          OR membership_row.effective_to > booking_row.start_time
      )
    ORDER BY COALESCE(plan.massage_free_per_week, 0) DESC,
             membership_row.effective_to DESC NULLS FIRST,
             membership_row.id
    LIMIT 1
) source ON true
WHERE massage_booking.booking_id = booking_row.id
  AND massage_booking.free_quota_used
  AND massage_booking.source_vip_membership_id IS NULL;

ALTER TABLE massage.massage_booking
    DROP CONSTRAINT ck_massage_booking_charge_mode;

ALTER TABLE massage.massage_booking
    ADD CONSTRAINT ck_massage_booking_charge_mode CHECK (
        (
            free_quota_used
            AND paid_amount = 0
            AND num_nonnulls(weekly_usage_id, recovery_credit_id) = 1
        )
        OR
        (
            NOT free_quota_used
            AND weekly_usage_id IS NULL
            AND recovery_credit_id IS NULL
            AND paid_amount > 0
        )
    );

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    (
        'CLASS_SESSION_INTERRUPT',
        'groupclass',
        'Record a class-session-wide service interruption'
    )
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'CLASS_SESSION_INTERRUPT'),
          ('OPERATION_MANAGER', 'CLASS_SESSION_INTERRUPT'),
          ('BRANCH_MANAGER', 'CLASS_SESSION_INTERRUPT'),
          ('RECEPTIONIST', 'CLASS_SESSION_INTERRUPT')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

SELECT public.apply_updated_at_triggers();
