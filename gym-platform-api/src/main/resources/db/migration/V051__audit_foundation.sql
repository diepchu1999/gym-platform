ALTER TABLE audit.audit_log
    ADD COLUMN actor_code VARCHAR(60) NOT NULL,
    ADD COLUMN entity_code VARCHAR(80) NOT NULL,
    ADD COLUMN branch_id BIGINT;

ALTER TABLE audit.audit_log
    ADD CONSTRAINT ck_audit_actor_reference
        CHECK (
            (actor_type = 'SYSTEM' AND actor_id IS NULL)
            OR (actor_type IN ('STAFF', 'MEMBER') AND actor_id IS NOT NULL)
        ),
    ADD CONSTRAINT ck_audit_actor_code_not_blank
        CHECK (btrim(actor_code) <> ''),
    ADD CONSTRAINT ck_audit_entity_code_not_blank
        CHECK (btrim(entity_code) <> '');

CREATE INDEX ix_audit_branch_created
    ON audit.audit_log(branch_id, created_at DESC, id DESC);
CREATE INDEX ix_audit_entity_code
    ON audit.audit_log(entity_type, entity_code, created_at DESC);
CREATE INDEX ix_audit_actor_code
    ON audit.audit_log(actor_type, actor_code, created_at DESC);

CREATE OR REPLACE FUNCTION audit.reject_audit_log_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only; % is forbidden', TG_OP
        USING ERRCODE = '23000', CONSTRAINT = 'ck_audit_log_append_only';
END;
$$;

CREATE TRIGGER trg_audit_log_append_only
BEFORE UPDATE OR DELETE ON audit.audit_log
FOR EACH ROW
EXECUTE FUNCTION audit.reject_audit_log_mutation();
