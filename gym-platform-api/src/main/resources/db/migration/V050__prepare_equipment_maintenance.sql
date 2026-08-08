-- P7.D Equipment and Maintenance. Existing equipment tables are empty.

CREATE SEQUENCE equipment.equipment_asset_code_seq;
CREATE SEQUENCE equipment.maintenance_ticket_code_seq;

ALTER TABLE equipment.equipment_asset
    ALTER COLUMN asset_code SET DEFAULT (
        'EQA-' || to_char(
            nextval('equipment.equipment_asset_code_seq'),
            'FM000000'
        )
    );

ALTER TABLE equipment.maintenance_ticket
    ALTER COLUMN ticket_code SET DEFAULT (
        'MTK-' || to_char(
            nextval('equipment.maintenance_ticket_code_seq'),
            'FM000000'
        )
    ),
    ALTER COLUMN reported_by SET NOT NULL,
    ALTER COLUMN issue_description SET NOT NULL,
    ADD COLUMN entered_by_staff_id BIGINT NOT NULL,
    ADD COLUMN resolution TEXT,
    ADD CONSTRAINT ck_maintenance_issue_description_non_blank
        CHECK (btrim(issue_description) <> ''),
    ADD CONSTRAINT ck_maintenance_resolution_flow CHECK (
        (
            status IN ('RESOLVED', 'CLOSED')
            AND resolved_at IS NOT NULL
            AND resolution IS NOT NULL
            AND btrim(resolution) <> ''
        )
        OR (
            status NOT IN ('RESOLVED', 'CLOSED')
            AND resolved_at IS NULL
            AND resolution IS NULL
        )
    );

ALTER TABLE equipment.maintenance_history
    ALTER COLUMN performed_by SET NOT NULL,
    ALTER COLUMN performed_at SET DEFAULT now(),
    ALTER COLUMN performed_at SET NOT NULL,
    ADD CONSTRAINT ck_maintenance_history_action_non_blank
        CHECK (btrim(action) <> '');

CREATE UNIQUE INDEX ux_equipment_asset_qr_code
    ON equipment.equipment_asset(qr_code)
    WHERE qr_code IS NOT NULL;

CREATE INDEX ix_equipment_branch_status_created
    ON equipment.equipment_asset(branch_id, status, created_at DESC);

CREATE INDEX ix_maintenance_ticket_branch_status_created
    ON equipment.maintenance_ticket(branch_id, status, created_at DESC);

CREATE INDEX ix_maintenance_history_equipment_created
    ON equipment.maintenance_history(equipment_id, created_at DESC);

INSERT INTO identity.rbac_permission (code, module, description)
VALUES
    ('MAINTENANCE_VIEW', 'equipment', 'View branch equipment and maintenance records'),
    ('MAINTENANCE_REPORT', 'equipment', 'Report equipment issues for staff or members')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'MAINTENANCE_VIEW'),
          ('SUPER_ADMIN', 'MAINTENANCE_REPORT'),
          ('OPERATION_MANAGER', 'MAINTENANCE_VIEW'),
          ('OPERATION_MANAGER', 'MAINTENANCE_REPORT'),
          ('BRANCH_MANAGER', 'MAINTENANCE_VIEW'),
          ('BRANCH_MANAGER', 'MAINTENANCE_REPORT'),
          ('RECEPTIONIST', 'MAINTENANCE_VIEW'),
          ('RECEPTIONIST', 'MAINTENANCE_REPORT'),
          ('MAINTENANCE_STAFF', 'MAINTENANCE_VIEW'),
          ('MAINTENANCE_STAFF', 'MAINTENANCE_REPORT')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission
  ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
