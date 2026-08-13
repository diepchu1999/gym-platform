# ADR-0013: Separate Admin And Member SPAs

> English version. Vietnamese (canonical): [`../../vi/decisions/adr-0013-separate-admin-member-spas.md`](../../vi/decisions/adr-0013-separate-admin-member-spas.md).

## Status
Accepted

## Context
P10 separates Keycloak clients, realm roles and API namespaces: admin uses `STAFF`
and `/api/v1/admin/**`; member uses `MEMBER` and `/api/v1/me/**` plus
`/api/v1/client/**`. Tokens carrying both roles fail closed on both sides.

## Decision
Use independent SPAs: `frontend-admin/` and a separate member-web project when it
is implemented. Each app owns its OIDC configuration, routes, API client and bundle.

## Consequences
This reduces accidental contract/API imports across audiences and avoids managing
two OIDC sessions in one bundle. Some UI infrastructure is duplicated; a shared
package is introduced only after a real reuse need exists.
