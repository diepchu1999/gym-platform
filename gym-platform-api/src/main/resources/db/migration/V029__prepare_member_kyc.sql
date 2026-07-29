-- P2 Member KYC preparation.
-- Existing V007 installations may already contain data, so business codes are
-- backfilled before NOT NULL/UNIQUE constraints are applied.

CREATE SEQUENCE kyc.kyc_request_code_seq;
CREATE SEQUENCE kyc.student_verification_code_seq;

ALTER TABLE kyc.kyc_request
    ADD COLUMN request_code VARCHAR(40);

UPDATE kyc.kyc_request
SET request_code = 'KYC-' || to_char(nextval('kyc.kyc_request_code_seq'), 'FM000000')
WHERE request_code IS NULL;

ALTER TABLE kyc.kyc_request
    ALTER COLUMN request_code
        SET DEFAULT ('KYC-' || to_char(nextval('kyc.kyc_request_code_seq'), 'FM000000')),
    ALTER COLUMN request_code SET NOT NULL,
    ADD CONSTRAINT uq_kyc_request_code UNIQUE (request_code);

ALTER TABLE kyc.student_verification
    ADD COLUMN verification_code VARCHAR(40);

UPDATE kyc.student_verification
SET verification_code = 'STU-' || to_char(nextval('kyc.student_verification_code_seq'), 'FM000000')
WHERE verification_code IS NULL;

ALTER TABLE kyc.student_verification
    ALTER COLUMN verification_code
        SET DEFAULT ('STU-' || to_char(nextval('kyc.student_verification_code_seq'), 'FM000000')),
    ALTER COLUMN verification_code SET NOT NULL,
    ADD CONSTRAINT uq_student_verification_code UNIQUE (verification_code);

ALTER TABLE kyc.kyc_request
    RENAME COLUMN front_image_url TO front_image_key;
ALTER TABLE kyc.kyc_request
    RENAME COLUMN back_image_url TO back_image_key;
ALTER TABLE kyc.student_verification
    RENAME COLUMN student_card_image_url TO student_card_image_key;

CREATE UNIQUE INDEX ux_kyc_member_pending
    ON kyc.kyc_request(member_id)
    WHERE status = 'PENDING';

CREATE UNIQUE INDEX ux_student_member_pending
    ON kyc.student_verification(member_id)
    WHERE status = 'PENDING';

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('OPERATION_MANAGER', 'KYC_APPROVE'),
          ('BRANCH_MANAGER', 'KYC_APPROVE'),
          ('CUSTOMER_CARE', 'KYC_APPROVE')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
