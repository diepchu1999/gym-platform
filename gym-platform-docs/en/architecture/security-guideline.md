# Security Guideline

## Authentication

Use JWT/session-based authentication based on final architecture decision.

Separate user account from member profile and staff profile.

### Staff/member token boundary

Every API must belong to an explicitly declared namespace. The final Spring
Security rule is `denyAll`, not `authenticated`:

| Existing namespace | Condition |
|---|---|
| `/actuator/health`, `/actuator/info`, `/actuator/prometheus` | Public, exact path |
| `POST /api/v1/payments/callback/*` | Public at the JWT boundary; callback verifies HMAC |
| `/api/v1/admin/**` | Has `STAFF`, does not have `MEMBER` |
| `/api/v1/checkins/**` | Has `STAFF`, does not have `MEMBER` |
| `/api/v1/me/**` | Has `MEMBER`, does not have `STAFF` |
| `/api/v1/client/**` | Has `MEMBER`, does not have `STAFF` |
| Every other path | Denied |

The staff claims endpoint is `GET /api/v1/admin/me`; the old `GET /api/v1/me`
path is no longer used. A token containing both `STAFF` and `MEMBER` receives 403
on both sides. One Keycloak principal cannot be linked to two `account_type`
values; a person who is both staff and member uses two accounts.

Inventory all endpoints before changing matchers. Runtime integration tests must
cover every namespace and detect endpoints outside the inventory. R6 in
`ArchitectureRulesTest` only reminds developers that `/me` controllers belong in
the member adapter package and requests must not accept `memberId`/`memberCode`;
R6 does **not** replace `denyAll`, runtime security tests, or SQL ownership
predicates.

### Member identity and IDOR prevention

- `MemberPrincipalService` resolves only from JWT `sub`, through an active
  `MEMBER` account, then finds the member by `user_account_id`.
- `/api/v1/me/**` requests must never accept `memberId` or `memberCode` from path,
  query, or body. Lists use the member ID resolved from the token.
- A detail endpoint may receive the resource business code, but SQL must include
  both `resource_code = :code AND member_id = :principalMemberId`.
- Member A using member B's resource code receives 404, not 403, so the API does
  not confirm that B's resource exists.
- Members do not use `rbac_role`/`rbac_permission`; realm role `MEMBER` is the
  coarse gate and the ownership predicate is the actual authorization boundary.

### Member account provisioning

- Only front-desk/management staff with branch-scoped `MEMBER_ACCOUNT_PROVISION`
  at the home branch may call
  `POST /api/v1/admin/members/{memberCode}/user-account`.
- The action is idempotent: first call creates and links the account; later calls
  re-send the setup email. A Keycloak user is identified by canonical username
  and the `memberCode` attribute.
- The API returns `setupEmailStatus=REQUESTED` after Keycloak accepts the email
  request. If the account is linked but Keycloak/SMTP cannot send, the API still
  returns success with `setupEmailStatus=RETRY_REQUIRED`; staff retry the same
  action instead of assuming the account was not created.
- Provision only profiles with valid email. Keycloak sends `VERIFY_EMAIL` and
  `UPDATE_PASSWORD`; the API never accepts or generates passwords.
- Confidential client `gym-api-provisioning` reads its secret from the environment
  and has only `realm-management.manage-users`.
- If Keycloak creation succeeds but the database transaction fails, retry finds
  the same user by username + `memberCode` and completes the link.
- Store member phones in canonical `0...` form. Normalize `+84...` to that form so
  the unique index detects duplicates. Block phone changes after linking until a
  Keycloak synchronization workflow exists. Future TODOs: SMS action links for
  members without email and a login-identifier change workflow.
- Audit provision and re-invite actions without storing Keycloak sub, password,
  token, or secret in the snapshot.
- Frontend/security backlog: disable Direct Access Grant for `gym-admin-web` when
  admin web fully moves to Authorization Code + PKCE; P10 does not change it.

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

### Self-service response checklist

Member self-service responses must never contain:

- CCCD, including masked values, or KYC/student-document object keys.
- CRM/customer-care notes or audit snapshots.
- Cost price, provider transaction data, or internal card/payment data.
- Database primary keys, `user_account_id`, Keycloak `sub`, roles, or permissions.
- Employee codes, internal staff contact details, or private staff data.
- Judgmental internal labels or statuses. A harmless field name such as `status`
  does not make an internal value customer-safe; in particular, member APIs must
  never expose `BLACKLISTED`.

Fetch only displayable data through narrow read APIs owned by each module. Do not
fetch sensitive data and then filter it out at the response/log/cache/trace layer.

Member APIs map `INACTIVE`/`SUSPENDED`/`BLACKLISTED` to the neutral
`ACCESS_RESTRICTED` status with guidance to contact the front desk. Automated
denylist checks catch structural leaks only; contract review must still examine the
meaning of every field.

Two approved contract notes:

- `/me/checkins` shares `list_checkins_by_member_id.sql` with the staff flow.
  `MemberCheckinRef` is the deliberate boundary that removes `membership_id` and
  `device_id`; changes to that SQL or check-in projection must preserve this boundary.
- `massage_service.internal_duration_minutes` may appear in member responses as
  `durationMinutes`: members need to know the massage duration. BR-040 treats it as
  internal operational configuration, not confidential data.

## QR Security

- `/api/v1/admin/me` and frontend button/route states are advisory UX only; they
  never replace backend permission and branch authorization.
- Front-desk scan responses may add only `memberCode`, `fullName`, and `checkinType`.
  Denied results may include identity after nonce/member resolution; unknown QR
  tokens return null. CCCD images and all KYC object keys are forbidden.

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
