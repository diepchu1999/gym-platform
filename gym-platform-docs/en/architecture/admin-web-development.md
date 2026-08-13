# Admin Web And Keycloak Theme

> English version. Vietnamese (canonical): [`../../vi/architecture/admin-web-development.md`](../../vi/architecture/admin-web-development.md).

## Local Development

1. Build the theme before starting Keycloak:

```bash
cd keycloak-theme-admin
npm ci
npm run build-keycloak-theme
```

2. Start infrastructure from the repository root:

```bash
export KEYCLOAK_PROVISIONING_CLIENT_SECRET=local-dev-only-change-me
docker compose -f infra/docker/docker-compose.yml up -d postgres keycloak redis
```

This value is local-only and must match the secret assigned to the provisioning
client by the realm import. Never commit an environment's real secret.

3. Run the backend on port 8080, then the admin web:

```bash
cd frontend-admin
cp .env.example .env.local
npm ci
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` to `http://localhost:8080`, so
local backend CORS is unnecessary. Production/UAT must use a same-origin reverse proxy.

## Authentication

- `gym-admin-web` uses Authorization Code + PKCE S256; Direct Access Grant is off.
- Tokens use `sessionStorage`; a 401 triggers one silent-renew retry.
- Logout invokes end-session and clears session caches.
- Keep `resetPasswordAllowed=false` until SMTP is configured and verified. Reset
  and update-password theme pages already exist, avoiding a fallback to default UI later.
- Realm-level `verifyEmail=false` only means Keycloak does not automatically require
  verification for **every** user. It does not disable the explicit `VERIFY_EMAIL`
  required action sent per member through execute-actions-email; the settings do not conflict.

### Theme Language

The realm enables only the `vi` locale and sets `defaultLocale=vi`, so the login
page has no language switcher. Neither Keycloak 26.1 nor Keycloakify 11.15's default
locale set includes Vietnamese; the theme must own this bundle.

[`messages_vi.ts`](../../../keycloak-theme-admin/src/login/messages_vi.ts) is the
complete list of 133 keys translated by the theme: 27 common actions/fields; 26
login/logout/session keys; 26 forgotten-password, email-verification and required-
action keys; 28 password/form validation keys; and 26 info/success/error/expired-
page keys. Keys outside these staff journeys still use Keycloakify's fallback and
must not be treated as translated. Add a page's keys before enabling any new
protocol journey.

## Permission And Branch Rules

`/api/v1/admin/me` resolves only from `jwt.sub` and returns the staff profile,
scope, assignments, and effective permissions. The frontend uses these to select
branches and hide unsuitable actions. This is advisory UX; backend authorization
remains authoritative.

Branch selection lives in the query string. Global staff see all active branches;
branch-scoped staff see assignments; a sole branch is auto-selected; unassigned
staff get an explicit state.

## Check-In Scan

Scan responses contain only member code, full name and check-in type when the nonce
can be resolved. Identity may be present on denied results after token/member
resolution; unknown nonces return `member=null`. CCCD images, object keys and KYC
data are never returned.

## Build And Verify

```bash
cd frontend-admin
npm run build
npm test
npm run lint

cd ../keycloak-theme-admin
npm run build-keycloak-theme
```

UAT uses `infra/docker/keycloak/Dockerfile`: a Node stage builds the theme, the JAR
is copied into Keycloak, `kc.sh build` runs, and Keycloak starts with `--optimized`.

The current frontend tests lock the three most fragile areas: API error normalization
and one-time 401 retry; all four branch-selection states; the package sale -> contract
signature -> counter payment flow through RTL/MSW; plus check-in denied-reason mapping.
Playwright coverage for PKCE login, logout, and the receptionist smoke loop is **not
implemented** in this slice. It remains explicit test debt, not existing coverage.
