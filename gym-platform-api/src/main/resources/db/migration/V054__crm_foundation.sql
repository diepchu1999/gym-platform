-- P8.D CRM: branch-scoped records, business codes, guarded lifecycle support,
-- and least-privilege permissions.

CREATE SEQUENCE crm.crm_lead_code_seq;
CREATE SEQUENCE crm.crm_care_task_code_seq;
CREATE SEQUENCE crm.crm_care_note_code_seq;
CREATE SEQUENCE crm.crm_ticket_code_seq;

ALTER TABLE crm.crm_lead
    ALTER COLUMN code SET DEFAULT (
        'CRL-' || to_char(nextval('crm.crm_lead_code_seq'), 'FM000000')
    ),
    ADD COLUMN branch_id BIGINT NOT NULL,
    ADD CONSTRAINT ck_crm_lead_name_non_blank CHECK (btrim(full_name) <> ''),
    ADD CONSTRAINT ck_crm_lead_conversion CHECK (
        (status = 'CONVERTED' AND converted_member_id IS NOT NULL)
        OR (status <> 'CONVERTED' AND converted_member_id IS NULL)
    );

ALTER TABLE crm.crm_care_task
    ADD COLUMN task_code VARCHAR(30) NOT NULL UNIQUE DEFAULT (
        'CCT-' || to_char(nextval('crm.crm_care_task_code_seq'), 'FM000000')
    ),
    ADD COLUMN branch_id BIGINT NOT NULL,
    ALTER COLUMN assigned_to SET NOT NULL,
    ALTER COLUMN due_at SET NOT NULL,
    ADD CONSTRAINT ck_crm_care_task_subject CHECK (
        member_id IS NOT NULL OR lead_id IS NOT NULL
    ),
    ADD CONSTRAINT ck_crm_care_task_done_result CHECK (
        status <> 'DONE' OR (result IS NOT NULL AND btrim(result) <> '')
    );

ALTER TABLE crm.crm_care_note
    ADD COLUMN note_code VARCHAR(30) NOT NULL UNIQUE DEFAULT (
        'CCN-' || to_char(nextval('crm.crm_care_note_code_seq'), 'FM000000')
    ),
    ADD COLUMN branch_id BIGINT NOT NULL,
    ALTER COLUMN author_staff_id SET NOT NULL,
    ADD CONSTRAINT ck_crm_care_note_non_blank CHECK (btrim(note) <> '');

ALTER TABLE crm.crm_ticket
    ALTER COLUMN ticket_code SET DEFAULT (
        'CRT-' || to_char(nextval('crm.crm_ticket_code_seq'), 'FM000000')
    ),
    ALTER COLUMN branch_id SET NOT NULL,
    ALTER COLUMN category SET NOT NULL,
    ALTER COLUMN description SET NOT NULL,
    ADD CONSTRAINT ck_crm_ticket_category_non_blank CHECK (btrim(category) <> ''),
    ADD CONSTRAINT ck_crm_ticket_description_non_blank CHECK (btrim(description) <> ''),
    ADD CONSTRAINT ck_crm_ticket_assignment CHECK (
        (status = 'NEW' AND assigned_to IS NULL)
        OR (status <> 'NEW' AND assigned_to IS NOT NULL)
    ),
    ADD CONSTRAINT ck_crm_ticket_resolution CHECK (
        (status IN ('RESOLVED', 'CLOSED') AND resolution IS NOT NULL AND btrim(resolution) <> '')
        OR (status NOT IN ('RESOLVED', 'CLOSED') AND resolution IS NULL)
    );

CREATE INDEX ix_crm_lead_branch_status_created
    ON crm.crm_lead(branch_id, status, created_at DESC, id DESC);
CREATE INDEX ix_crm_care_task_branch_status_due
    ON crm.crm_care_task(branch_id, status, due_at, id);
CREATE INDEX ix_crm_care_note_branch_member_created
    ON crm.crm_care_note(branch_id, member_id, created_at DESC, id DESC);
CREATE INDEX ix_crm_ticket_branch_status_created
    ON crm.crm_ticket(branch_id, status, created_at DESC, id DESC);

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('CRM_VIEW', 'crm', 'View branch CRM records'),
    ('CRM_LEAD_MANAGE', 'crm', 'Create and progress branch leads'),
    ('CRM_CARE_MANAGE', 'crm', 'Manage branch care tasks and notes'),
    ('CRM_TICKET_CREATE', 'crm', 'Create branch customer-care tickets'),
    ('CRM_TICKET_MANAGE', 'crm', 'Assign and progress branch customer-care tickets')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'CRM_VIEW'),
          ('OPERATION_MANAGER', 'CRM_VIEW'),
          ('BRANCH_MANAGER', 'CRM_VIEW'),
          ('CUSTOMER_CARE', 'CRM_VIEW'),
          ('SALES', 'CRM_VIEW'),
          ('RECEPTIONIST', 'CRM_VIEW'),
          ('MARKETING_STAFF', 'CRM_VIEW'),

          ('SUPER_ADMIN', 'CRM_LEAD_MANAGE'),
          ('OPERATION_MANAGER', 'CRM_LEAD_MANAGE'),
          ('BRANCH_MANAGER', 'CRM_LEAD_MANAGE'),
          ('SALES', 'CRM_LEAD_MANAGE'),
          ('RECEPTIONIST', 'CRM_LEAD_MANAGE'),
          ('MARKETING_STAFF', 'CRM_LEAD_MANAGE'),

          ('SUPER_ADMIN', 'CRM_CARE_MANAGE'),
          ('OPERATION_MANAGER', 'CRM_CARE_MANAGE'),
          ('BRANCH_MANAGER', 'CRM_CARE_MANAGE'),
          ('CUSTOMER_CARE', 'CRM_CARE_MANAGE'),
          ('RECEPTIONIST', 'CRM_CARE_MANAGE'),

          ('SUPER_ADMIN', 'CRM_TICKET_CREATE'),
          ('OPERATION_MANAGER', 'CRM_TICKET_CREATE'),
          ('BRANCH_MANAGER', 'CRM_TICKET_CREATE'),
          ('CUSTOMER_CARE', 'CRM_TICKET_CREATE'),
          ('RECEPTIONIST', 'CRM_TICKET_CREATE'),

          ('SUPER_ADMIN', 'CRM_TICKET_MANAGE'),
          ('OPERATION_MANAGER', 'CRM_TICKET_MANAGE'),
          ('BRANCH_MANAGER', 'CRM_TICKET_MANAGE'),
          ('CUSTOMER_CARE', 'CRM_TICKET_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
