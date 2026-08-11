# Security Guideline

## Authentication

Use JWT/session-based authentication based on final architecture decision.

Separate user account from member profile and staff profile.

## Authorization

Use RBAC with branch scope.

Examples:
- Super Admin can access all branches.
- Branch Manager can access only assigned branches.
- Receptionist can create member, sell package, check in customer, and sell POS items at assigned branch.
- PT can view own schedule and own customers.
- PT cannot see who rated them.
- Manager can see rating author for internal handling.

### Permission migration convention

- Every migration that creates a **NEW** permission must explicitly grant that
  permission to `SUPER_ADMIN` in the same migration. The `CROSS JOIN` in `V005`
  only covered permissions that existed when `V005` ran; it does not automatically
  cover permissions added later.
- A backfill migration may `CROSS JOIN` the complete permission catalog with the
  `SUPER_ADMIN` role and use `ON CONFLICT DO NOTHING`, but it does not replace the
  grant required in each permission-creation migration.

### AI READ / AI WRITE checklist for new endpoints

Before finalizing permissions for each endpoint:

- **AI READ:** list the actual roles that must be able to view the endpoint data.
- **AI WRITE:** separately list the roles allowed to create, update, transition
  status, or perform a sensitive action; read access does not imply write access.
- Compare both lists with the actors/use cases in `modules/*.md`; verify that the
  migration grants every business role and always includes `SUPER_ADMIN` for a
  new permission.

## Sensitive Data

Sensitive data:
- CCCD number.
- CCCD image.
- Student card image.
- Payment data.
- Contract data.
- Rating author.

Rules:
- Do not expose sensitive data to unauthorized roles.
- Store files in object storage with private access.
- Use signed URLs for temporary access if needed.
- Mask CCCD in most UI responses.
- Audit all KYC approval/rejection actions.
- Audit snapshots must never contain CCCD/hash, tokens, secrets/passwords, card
  data, or sensitive-document object keys. Pass typed objects through
  `audit.api.AuditRecorder`; never assemble raw JSON.
- Audit reads require branch-scoped `AUDIT_VIEW` for `branchCode`. Do not audit
  ordinary list/detail reads; audit KYC-document and contract-document
  view/download operations and data exports when those endpoints are built.

## QR Security

- QR token should expire within 30-60 seconds.
- QR token should include nonce or one-time-use identifier.
- Issuing a front-desk QR requires branch-scoped `CHECKIN_SUPPORT` for `branchCode`.
- A guarded PostgreSQL atomic update is the sole nonce-consumption authority; Redis
  does not store or delete the nonce.
- Policy denial does not consume the token or leave a duplicate-scan lock.
- Prevent duplicate scan within 3-5 minutes.
- Do not encode sensitive member data directly in QR.

## Payment Security

- Verify callback signature when provider supports it.
- Use idempotency on provider transaction id/order code.
- Never process the same payment callback twice.
- Audit refunds and manual payment confirmation.

## File Upload

- Validate file type and size.
- Store original file metadata.
- Scan files if infrastructure supports it.
- Never expose raw storage path publicly.
