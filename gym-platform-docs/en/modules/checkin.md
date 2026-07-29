# Module: QR Check-in

## Purpose

Allow members to enter gym branches using temporary QR code.

## Actors

- Member
- Receptionist
- Branch Manager
- Super Admin

## Business Rules

- Main paid packages have unlimited check-in.
- Trial can check in only once per day.
- QR token expires after 30-60 seconds.
- QR token should be one-time-use.
- Prevent duplicate scan within 3-5 minutes.
- All main packages are valid across all branches.
- Trial has no time-window restriction.
- Trial check-in requires CCCD KYC to remain `APPROVED` (BR-006).

## Main Flow

1. Member opens app.
2. App requests temporary QR token.
3. Member scans QR at branch.
4. Backend validates token, member, package, and branch.
5. Backend creates check-in record.
6. Gate/reception allows access.

## Suggested Data Fields

Checkin Token:
- id
- member_id
- nonce
- expires_at
- used_at
- status

Checkin Log:
- id
- member_id
- branch_id
- package_id
- checkin_time
- result
- denied_reason
- device_id

## API Suggestions

- `POST /checkins/qr-tokens`
- `POST /checkins/scan`
- `GET /members/{id}/checkins`
- `GET /branches/{id}/checkins`

## Denied Reasons

- QR_EXPIRED
- QR_ALREADY_USED
- DUPLICATE_SCAN
- MEMBER_BLOCKED
- PACKAGE_EXPIRED
- TRIAL_DAILY_LIMIT_REACHED
- KYC_REQUIRED
- BRANCH_UNAVAILABLE

## Race Conditions

- Same QR scanned multiple times.
- Trial member scans multiple branches on same day.
- Multiple gate devices process same token.

Use transaction and unique/atomic update on token usage.

## Tests

- Paid member check-in success.
- Trial member first check-in success.
- Trial second check-in same day denied.
- A directly-created TRIAL membership without approved KYC is denied with `KYC_REQUIRED`.
- Expired QR denied.
- Used QR denied.
- Duplicate scan denied.

## Technical Notes (implementation)

> Implementation detail only — does NOT change the business rules above. See ADR-0009 (Redis) + `architecture/solution-architecture.md`.

- **Redis (ephemeral)**: owner-token duplicate-scan lock (3–5 minute window),
  rate limiting, and caches; it does not store the nonce.
- **PostgreSQL (source of truth)**: QR token TTL + guarded atomic nonce consumption,
  trial daily limit, and check-in logs.
- Policy runs before lock/consume. Policy denial is logged but does not burn the
  token or lock the member; only ALLOWED retains the duplicate lock until TTL.
- An unknown nonce emits an application warning (it cannot create a
  `checkin_log` row because the required `member_id` is unknown).
- `POST /checkins/qr-tokens` requires `branchCode` and branch-scoped
  `CHECKIN_SUPPORT`.
