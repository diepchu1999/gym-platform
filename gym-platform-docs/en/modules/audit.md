# Module: Audit

> English mirror. Vietnamese (canonical): [`../../vi/modules/audit.md`](../../vi/modules/audit.md).

## Purpose

Keep an immutable trail of sensitive operations for incident investigation,
reconciliation, and internal control. Audit is cross-cutting, but business
modules may only call the narrow `audit.api.AuditRecorder` port; they never
write directly to the `audit` schema.

## Write Model

- Audit is written in the **same transaction** as the business operation using
  `Propagation.MANDATORY`. If the operation rolls back, its audit record rolls
  back as well, so the log never claims that a change succeeded when the source
  data did not change.
- The caller supplies typed snapshot objects. Audit uses `ObjectMapper` to
  inspect and serialize JSON; callers do not build raw JSON or use
  AOP/reflection to auto-diff objects.
- Staff actors come from `StaffPrincipalRef`; a `SYSTEM` actor has a null
  `actor_id`. `actor_code`, `entity_code`, and `branch_id` are snapshotted when
  written so records remain readable by business code without cross-schema
  queries.
- An HTTP filter supplies the IP through `security.api.RequestContextProvider`.
  Background work without an HTTP context stores a null `ip_address`.

## Append-only

`audit.audit_log` permits `INSERT` only. The `trg_audit_log_append_only` trigger
rejects every `UPDATE` and `DELETE`, including direct SQL. There is no audit
update or delete API.

## Data That Must Never Be Written

Audit snapshots must not contain CCCD numbers, identity hashes, tokens,
secrets/passwords, card data, CCCD/student-card object keys, or contract
document keys. Audit data is long-lived and broadly readable, so copying
sensitive data into it would create another leakage point.

Free-form source data, such as an adjustment reason, is only snapshotted as
`reasonProvided`; the full value remains on the owning entity under that
module's read permissions.

## Operations Covered in P8.A

- KYC approve/reject/resubmit and student-verification approve/reject.
- Contract signature confirmation, package-sale creation, and counter-payment
  confirmation.
- Installment approval, rejection, and disbursement confirmation.
- Staff booking cancellation.
- Purchase-order create/order/receive; stock-transfer
  create/dispatch/complete/cancel; stock adjustment.

Business outbox events remain separate through `messaging.api`; audit does not
replace the outbox, and the outbox does not replace audit.

## Reading Audit

`GET /api/v1/admin/audit-logs` requires `branchCode` and branch-scoped
`AUDIT_VIEW`. It supports `action`, `entityType`, `entityCode`, `actorCode`,
`from`, and `to` filters; pagination uses `count(*) OVER()` and exposes no PK.

Ordinary list/detail reads are not audited. Future sensitive-data endpoints
must audit KYC-document and contract-document view/download operations and data
exports.

## Tests

- `AuditSnapshotPolicyTests`: rejects sensitive fields in nested snapshots.
- `AuditLogAppendOnlyIntegrationTests`: verifies `MANDATORY` and the append-only
  trigger against real PostgreSQL.
- `RequestContextCaptureFilterTests`: verifies request-only IP capture and
  ThreadLocal cleanup.
