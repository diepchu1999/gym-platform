-- P8.B Rating: one source of truth, privacy-by-default, and branch-scoped reads.

DROP TABLE pt.pt_rating;

ALTER TABLE rating.rating
    ADD COLUMN branch_id BIGINT NOT NULL, -- logical ref -> branch.branch
    ALTER COLUMN author_visible_to_subject SET DEFAULT false;

ALTER TABLE rating.rating
    ADD CONSTRAINT ck_rating_pt_booking_required
        CHECK (subject_type <> 'PT' OR booking_id IS NOT NULL),
    ADD CONSTRAINT ck_rating_pt_author_hidden
        CHECK (subject_type <> 'PT' OR author_visible_to_subject = false);

CREATE UNIQUE INDEX ux_rating_pt_booking_once
    ON rating.rating(booking_id)
    WHERE subject_type = 'PT';

CREATE INDEX ix_rating_branch_subject_created
    ON rating.rating(branch_id, subject_type, created_at DESC, id DESC);

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('RATING_VIEW', 'rating', 'View ratings without author identity')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'RATING_VIEW'),
          ('OPERATION_MANAGER', 'RATING_VIEW'),
          ('BRANCH_MANAGER', 'RATING_VIEW'),
          ('CUSTOMER_CARE', 'RATING_VIEW'),
          ('PERSONAL_TRAINER', 'RATING_VIEW'),
          ('CLASS_INSTRUCTOR', 'RATING_VIEW')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
