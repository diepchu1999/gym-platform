# Module: Member + KYC

## Purpose

Manage member profile, lead conversion, CCCD KYC, student verification, and trial eligibility.

## Actors

- Member
- Receptionist
- CSKH
- Branch Manager
- Super Admin

## Main Features

- Register member online.
- Register member at counter.
- Manage member profile.
- Upload CCCD for KYC.
- Approve/reject/request resubmit KYC.
- Upload student card for student verification.
- Approve/reject student verification.
- Track trial usage by CCCD.
- Track member status and history.

## Business Rules

- Trial requires approved CCCD KYC.
- One CCCD can use trial only once.
- Trial is 7 days free.
- Trial allows 1 check-in per day.
- Trial includes 1 group class trial session.
- Student discount requires approved student verification.
- CCCD should not be exposed in full to unauthorized roles.

## Suggested Data Fields

Member:
- id
- code
- full_name
- phone
- email
- gender
- date_of_birth
- home_branch_id
- status
- created_at
- updated_at

KYC Request:
- id
- member_id
- identity_type
- identity_number_masked
- identity_number_hash
- front_image_url
- back_image_url
- status
- submitted_at
- reviewed_by
- reviewed_at
- rejection_reason

Student Verification:
- id
- member_id
- school_name
- student_card_image_url
- status
- expired_at
- reviewed_by
- reviewed_at

Trial Usage:
- id
- member_id
- identity_number_hash
- trial_started_at
- trial_ended_at
- status

## API Suggestions

- `POST /members`
- `GET /members/{id}`
- `PATCH /members/{id}`
- `POST /members/{id}/kyc-requests`
- `POST /kyc-requests/{id}/approve`
- `POST /kyc-requests/{id}/reject`
- `POST /kyc-requests/{id}/request-resubmit`
- `POST /members/{id}/student-verifications`
- `POST /student-verifications/{id}/approve`
- `POST /student-verifications/{id}/reject`
- `POST /api/v1/admin/members/{memberCode}/user-account`
- `POST /api/v1/admin/members/{memberCode}/restore`

Status restoration requires `MEMBER_STATUS_RESTORE`, a reason, and audit. Only
`INACTIVE`/`SUSPENDED` can return to `ACTIVE`; `BLACKLISTED` is strictly blocked.
The action does not reactivate a membership or contract.

## Member login account (P10.1)

- Account provisioning is a deliberate front-desk/management action guarded by
  `MEMBER_ACCOUNT_PROVISION` at the member's home branch. Member creation does not
  depend on Keycloak availability.
- Keycloak username is the canonical Vietnamese phone in `0...` form; email login
  uses the Keycloak email field with `loginWithEmailAllowed`. `090...` and
  `+8490...` normalize to the same stored phone and cannot create duplicate members.
- A valid email is required before provisioning. Keycloak sends `VERIFY_EMAIL` and
  `UPDATE_PASSWORD`; the backend never creates or receives a member password.
- Provisioning is idempotent. Retrying reuses the Keycloak user and database account
  and sends the setup actions again.
- The response distinguishes `setupEmailStatus=REQUESTED` from `RETRY_REQUIRED`.
  The latter means the account is already linked but email was not requested
  successfully; staff retry the same endpoint after fixing SMTP/Keycloak.
- Once an account is linked, phone changes are blocked until a workflow updates
  Keycloak and the application atomically. Members without email continue to use
  front-desk service; SMS onboarding is outside P10.1.

## Read-only member self-service (P10.2)

- Member endpoints are `GET /api/v1/me/profile`, `/membership`, `/checkins`,
  `/bookings`, `/bookings/{bookingCode}`, and `/entitlements`. They accept only the
  JWT `sub`; requests do not accept `memberId` or `memberCode`.
- `MemberPrincipalService` resolves `sub -> memberId`. A booking detail query must
  match both its business code and `member_id`; using another member's code returns
  404 so the API does not confirm that resource exists.
- Booking lists use `count(*) OVER()`, one branch batch query, and at most one batch
  query for each vertical present on the page. A populated page uses no more than
  six queries regardless of booking count; an empty page runs only the booking query.
- Entitlements are separated into `groupClassPasses`, `ptSessionPasses`,
  `privateRoomQuota`, and `massageQuota` because session passes, monthly quota, and
  weekly quota have different contracts.
- Profile does not expose raw `MemberStatus`. `ACTIVE` remains `ACTIVE`, while
  `INACTIVE`/`SUSPENDED`/`BLACKLISTED` all become `ACCESS_RESTRICTED` with guidance
  to contact the front desk. It does not expose `statusReason` or judgmental labels.
- Restricted members may still read their own data; only the identity account must
  remain `ACTIVE`. P10.2 does not change the status flow or create a path back to
  `ACTIVE`.

## Edge Cases

- Same phone used by existing member.
- CCCD already used for trial.
- KYC rejected and member uploads again.
- Member tries to activate trial before KYC approved.
- Staff tries to view full CCCD without permission.
- Student verification expired.

## Tests

- Register member successfully.
- Reject duplicate phone/email according to rule.
- Submit KYC.
- Approve KYC.
- Reject KYC.
- Prevent second trial with same CCCD.
- Mask CCCD in normal responses.
