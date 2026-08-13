# ADR-0015: Keycloakify Login Theme

> English version. Vietnamese (canonical): [`../../vi/decisions/adr-0015-keycloakify-login-theme.md`](../../vi/decisions/adr-0015-keycloakify-login-theme.md).

## Status
Accepted

## Decision
Use Keycloakify with React/TypeScript for the `gym-admin` theme while retaining
Authorization Code + PKCE. The SPA never implements a password form. Keycloakify's
`DefaultPage` preserves all protocol pages (login, verify email, update/reset
password, info, error, logout) while a shared template/style supplies admin branding.

Select the theme per client with `login_theme`; `gym-member-web` does not use the
admin theme. Local development mounts the JAR; UAT uses a custom Keycloak image
built with `kc.sh build`.
The realm enables only `vi`. Because neither Keycloak 26.1 nor Keycloakify ships a
default Vietnamese bundle, the theme maintains `messages_vi` for every enabled staff journey.

## Consequences
The UI matches the React stack without reimplementing credential handling. Theme
changes require rebuilding the JAR, checking message-key coverage, and verifying
Keycloakify compatibility when Keycloak is upgraded.
