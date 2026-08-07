-- P6.C1 private-room catalog, business codes, and branch-scoped permissions.

CREATE SEQUENCE privateroom.private_room_code_seq;

ALTER TABLE privateroom.private_room
    ALTER COLUMN code SET DEFAULT (
        'PRR-' || to_char(nextval('privateroom.private_room_code_seq'), 'FM000000')
    ),
    ALTER COLUMN room_id SET NOT NULL;

CREATE UNIQUE INDEX ux_private_room_physical_room
    ON privateroom.private_room(room_id);

CREATE INDEX ix_private_room_branch_status
    ON privateroom.private_room(branch_id, status, code);

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('PRIVATE_ROOM_VIEW', 'privateroom', 'View private-room catalog and booking calendar'),
    ('PRIVATE_ROOM_MANAGE', 'privateroom', 'Manage private-room catalog and operational status'),
    ('PRIVATE_ROOM_CLEANING_COMPLETE', 'privateroom', 'Mark private-room cleaning as complete')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'PRIVATE_ROOM_VIEW'),
          ('OPERATION_MANAGER', 'PRIVATE_ROOM_VIEW'),
          ('BRANCH_MANAGER', 'PRIVATE_ROOM_VIEW'),
          ('RECEPTIONIST', 'PRIVATE_ROOM_VIEW'),
          ('CUSTOMER_CARE', 'PRIVATE_ROOM_VIEW'),
          ('SUPER_ADMIN', 'PRIVATE_ROOM_MANAGE'),
          ('OPERATION_MANAGER', 'PRIVATE_ROOM_MANAGE'),
          ('BRANCH_MANAGER', 'PRIVATE_ROOM_MANAGE'),
          ('SUPER_ADMIN', 'PRIVATE_ROOM_CLEANING_COMPLETE'),
          ('OPERATION_MANAGER', 'PRIVATE_ROOM_CLEANING_COMPLETE'),
          ('BRANCH_MANAGER', 'PRIVATE_ROOM_CLEANING_COMPLETE'),
          ('RECEPTIONIST', 'PRIVATE_ROOM_CLEANING_COMPLETE'),
          ('CLEANER', 'PRIVATE_ROOM_CLEANING_COMPLETE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

