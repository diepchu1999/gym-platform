# ADR-0006: Use Keycloak for Authentication

> English version. Vietnamese (canonical): [`../../vi/decisions/adr-0006-use-keycloak-for-authentication.md`](../../vi/decisions/adr-0006-use-keycloak-for-authentication.md).

## Status
Proposed

## Context
The platform needs login, token issuance, password policy, session management, and later MFA/OTP/social login for both staff and members across multiple branches. Building and maintaining a secure in-house auth (password hashing, token rotation, account recovery) is costly and risky. Authorization in this system is **branch-scoped** (e.g. Branch Manager only at assigned branches), which realm roles alone cannot express cleanly.

## Decision
Use **Keycloak** as the OIDC/OAuth2 Identity Provider for **authentication only**. The Spring Boot monolith acts as an **OAuth2 resource server** validating JWTs via Keycloak's JWKS. **Branch-scoped authorization stays in the application** (`rbac_*` + `staff_branch_assignment`). The app DB stores no passwords; `identity_user_account` maps internal principals to the Keycloak `sub` (`keycloak_user_id`).

Members sign in through Keycloak's hosted login page using Authorization Code +
PKCE S256. The Keycloak `username` is the Vietnamese phone number canonicalized to
the local `0...` format, the `email` field stores the email address, and the realm
enables `loginWithEmailAllowed`. The same form therefore accepts either phone or
email without a custom SPI. The backend never receives, stores, or forwards a
password. Direct Access Grant is disabled for `gym-member-web`; password grant is
kept only on `gym-dev-cli` for local smoke tests.

Realm roles `STAFF` and `MEMBER` are mutually exclusive coarse-grained gates. Staff
permissions remain database-backed and branch-scoped. Members do not participate
in staff RBAC; ownership is enforced through
`JWT.sub -> identity_user_account -> member_profile`.

## Consequences
Positive: offload credential security, MFA, sessions; standard OIDC; SSO across admin/member web. Trade-offs: extra infra to run (Keycloak + its DB); identity becomes external (need mapping + provisioning sync); local dev needs a realm setup.

## Rules
- Realm `gym-platform`; clients `gym-admin-web`, `gym-member-web` (public + PKCE); API = resource server.
- Validate JWT via `issuer-uri` + JWKS; never trust client-supplied roles for branch authorization.
- Keep fine-grained, branch-scoped permission checks in the application layer.
- Reject a token containing both `STAFF` and `MEMBER` from both staff and member
  namespaces. A person who is both a customer and an employee must use two separate
  Keycloak accounts.
- Provision member users only through a dedicated confidential service account
  with the minimum user-management role. The backend assigns `MEMBER`; clients
  cannot choose roles.
- Initially provision a member account only when the profile has a valid email.
  Keycloak sends `VERIFY_EMAIL` and `UPDATE_PASSWORD` actions; the backend never
  generates a password. Members without email continue to be served at the front
  desk; an SMS action link is a future-epic TODO.
- Retain Keycloak login events for 30 days. The application does not audit every
  login or ordinary self-service read.
- Supersedes the password-based identity assumption in `data-model/p1-identity-org.md`.
