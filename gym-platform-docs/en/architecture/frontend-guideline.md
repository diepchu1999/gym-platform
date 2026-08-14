# Frontend Guideline

## Technical Baseline
- React.
- TypeScript.
- Vite for build and local development.
- React Router for routing.
- TanStack Query for server state and caching.
- React Hook Form + Zod (`z.infer`) for forms and runtime contracts.
- Material UI + MUI X Data Grid Community for admin UI and data tables.
- `oidc-client-ts` + `react-oidc-context` for Authorization Code + PKCE S256.
- Web application first.
- No mobile app in initial phase.
- Use modern React patterns with functional components and hooks.

## Application Targets
Initial web targets:
- Admin web.
- Staff/branch operation screens.
- Member-facing web can be added after core admin flows.

Admin and member web are **separate SPAs**. P10 separates Keycloak clients, realm
roles and API namespaces; a token carrying both `STAFF` and `MEMBER` is denied on
both sides. Do not import admin API clients into member web or vice versa. See ADR-0013.

## Recommended Structure

```text
src/
 ├── app/                 # app bootstrap, router, providers
 ├── shared/              # shared UI, utils, hooks, API client
 ├── features/
 │   ├── member/
 │   ├── kyc/
 │   ├── package/
 │   ├── contract/
 │   ├── payment/
 │   ├── checkin/
 │   ├── booking/
 │   ├── group-class/
 │   ├── pt/
 │   ├── private-room/
 │   ├── inventory/
 │   ├── pantry/
 │   └── equipment/
 └── pages/               # route-level screens if using page folder
```

## TypeScript Rule
- Do not use plain JavaScript for main source files.
- API request/response models must be typed.
- Avoid `any` unless there is a clear reason.
- Use domain-specific types/enums for statuses.

## API Integration
- Keep API client functions separated from UI components.
- UI components should not construct raw URLs everywhere.
- Centralize auth token handling.
- Centralize error handling for business errors.
- Parse the envelope and `data` with Zod in API modules. Infer types with
  `z.infer` instead of declaring the same contract twice.
- Preserve backend `code` and `message` for `409` and show them near the failed action.
- On `401`, silently renew and retry exactly once. Never retry `403`, `409`, or mutations.

## Authentication And Branch Context

- OIDC state/tokens use `sessionStorage`: this limits persistence compared with
  `localStorage`, but does not remove XSS risk; CSP and avoiding untrusted HTML
  remain mandatory. The SPA never receives passwords.
- Logout invokes OIDC end-session and clears query cache/session state.
- The selected branch lives in the query string. Context reflects the URL rather
  than becoming another source of truth; `localStorage` is only a next-open fallback.
- `/api/v1/admin/me` supports UI rendering of profile, assignments and permissions.
  It is not a security boundary; every backend endpoint still authorizes requests.

## First Admin Slice

`frontend-admin/` implements the front-desk loop: sign in -> find/create member ->
KYC -> package sale -> contract sign -> counter payment -> QR check-in. Resource
URLs use business codes, never database primary keys.

Scan results contain only `memberCode`, `fullName` and check-in type when the
backend resolves the token. Expired/used QR tokens may still identify the member
when the nonce can be resolved; unknown nonces return `null` identity. CCCD images
and KYC object keys are never returned.

The group-class slice adds this loop: contract-free class-pass sale -> weekly
schedule -> booking -> roster -> attendance -> cancellation/restoration. Desktop
uses seven day columns; tablet uses a day segmented control over the same data and
components. Playwright coverage for PKCE, logout and the front-desk smoke loop
remains the explicit debt recorded in `admin-web-development.md`; P14 does not
silently treat it as complete.

## UI/UX Baseline
Admin screens should prioritize operational speed:
- Search member by phone/CCCD/member code.
- Quick check-in support.
- Booking calendar views.
- Payment status visibility.
- Branch filter everywhere relevant.
- Clear status badges.

## Documentation Rule
When choosing frontend libraries such as UI kit, router, query/caching, state management, or form library, update this file and create an ADR if the decision is important.
